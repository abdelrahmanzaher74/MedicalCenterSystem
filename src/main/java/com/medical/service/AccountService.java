package com.medical.service;

import com.medical.model.Account;
import com.medical.model.Doctor;
import com.medical.model.Patient;
import com.medical.model.Role;
import com.medical.model.SignInToken;
import com.medical.model.SignedIn;
import com.medical.util.Database;
import com.medical.util.PasswordUtil;
import com.medical.util.Settings;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import org.hibernate.exception.ConstraintViolationException;

/** Accounts, passwords and open sign-ins. The site and the app use the same sign-ins. */
public final class AccountService {

    public static final Duration SIGN_IN_LASTS = Duration.ofDays(30);

    private static final SecureRandom RANDOM = new SecureRandom();
    /** Checked when the username does not exist, so a wrong username takes as long as a wrong password. */
    private static final String NOBODY = "$2a$10$" + "N".repeat(53);

    private AccountService() {
    }

    // ---------- Sign in and out ----------

    /** Checks the password and returns a new token, or null when the username or the password is wrong. */
    public static String signIn(String username, String password) {
        Account account = Database.call(em -> find(em, username));
        boolean right = PasswordUtil.matches(password, account == null ? NOBODY : account.getPassword());
        return account == null || !right ? null : openSignIn(account.getId());
    }

    private static String openSignIn(int accountId) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Database.run(em -> {
            SignInToken signIn = new SignInToken();
            signIn.setTokenHash(hash(token));
            signIn.setAccount(em.getReference(Account.class, accountId));
            signIn.setExpiresAt(Clinic.now().plus(SIGN_IN_LASTS));
            em.persist(signIn);
        });
        return token;
    }

    /** Returns who owns this token, or null when it is unknown, old, or signed out. */
    public static SignedIn whoHas(String token) {
        if (token == null || token.length() > 100) {
            return null;
        }
        return Database.call(em -> em.createQuery("SELECT s.account FROM SignInToken s LEFT JOIN FETCH s.account.patient"
                        + " LEFT JOIN FETCH s.account.doctor WHERE s.tokenHash = :hash AND s.expiresAt > :now", Account.class)
                .setParameter("hash", hash(token)).setParameter("now", Clinic.now())
                .getResultStream().findFirst().map(AccountService::describe).orElse(null));
    }

    private static SignedIn describe(Account account) {
        Patient patient = account.getPatient();
        Doctor doctor = account.getDoctor();
        String name = patient != null ? patient.getName() : doctor != null ? doctor.getName() : account.getUsername();
        return new SignedIn(account.getId(), account.getUsername(), name, account.getRole(),
                patient == null ? null : patient.getId(), doctor == null ? null : doctor.getId(), account.isDemo());
    }

    public static void signOut(String token) {
        Database.run(em -> em.createQuery("DELETE FROM SignInToken s WHERE s.tokenHash = :hash")
                .setParameter("hash", hash(token)).executeUpdate());
    }

    static void forgetOldSignIns() {
        Database.run(em -> em.createQuery("DELETE FROM SignInToken s WHERE s.expiresAt < :now")
                .setParameter("now", Clinic.now()).executeUpdate());
    }

    // ---------- New accounts ----------

    /** Opens an account for a new patient. Signing up never gives any other role. */
    public static void signUp(String name, String username, String password, String phone, String gender, LocalDate birthDate) {
        String hash = PasswordUtil.hash(checkPassword(password));
        String cleanUsername = checkUsername(username);
        save(em -> {
            Patient patient = new Patient();
            patient.setName(name);
            patient.setPhone(phone);
            patient.setGender(gender);
            patient.setBirthDate(birthDate);
            em.persist(patient);
            return newAccount(cleanUsername, hash, Role.PATIENT, patient, null);
        });
    }

    /** The admin opens accounts for the people who work in the center. */
    public static void create(String username, String password, Role role, Integer doctorId) {
        if (role == Role.PATIENT) {
            throw Problem.invalid("Patients open their own accounts from the sign-up page");
        }
        String hash = PasswordUtil.hash(checkPassword(password));
        String cleanUsername = checkUsername(username);
        save(em -> {
            Doctor doctor = null;
            if (role == Role.DOCTOR) {
                doctor = doctorId == null ? null : em.find(Doctor.class, doctorId);
                if (doctor == null) {
                    throw Problem.invalid("Choose which doctor this account is for");
                }
            }
            return newAccount(cleanUsername, hash, role, null, doctor);
        });
    }

    private static Account newAccount(String username, String hash, Role role, Patient patient, Doctor doctor) {
        Account account = new Account();
        account.setUsername(username);
        account.setPassword(hash);
        account.setRole(role);
        account.setPatient(patient);
        account.setDoctor(doctor);
        return account;
    }

    private static void save(Function<EntityManager, Account> work) {
        try {
            Database.run(em -> {
                Account account = work.apply(em);
                if (find(em, account.getUsername()) != null) {
                    throw usernameUsed();
                }
                if (account.getDoctor() != null && !em.createQuery("SELECT a.id FROM Account a WHERE a.doctor = :doctor", Integer.class)
                        .setParameter("doctor", account.getDoctor()).getResultList().isEmpty()) {
                    throw Problem.conflict("doctor_has_account", "This doctor already has an account");
                }
                em.persist(account);
            });
        } catch (ConstraintViolationException e) {
            throw usernameUsed();
        }
    }

    private static Problem usernameUsed() {
        return Problem.conflict("username_used", "This username is taken. Choose another one");
    }

    /**
     * The first admin comes from the host's settings. After that the admin changes the password on the site.
     * If it is ever forgotten, put another name in ADMIN_USERNAME and a new admin is created.
     */
    static void createFirstAdmin() {
        String username = Settings.get("ADMIN_USERNAME", "admin").toLowerCase(Locale.ROOT);
        String password = Settings.get("ADMIN_PASSWORD", null);
        if (password != null && Database.call(em -> find(em, username)) == null) {
            create(username, password, Role.ADMIN, null);
        }
    }

    // ---------- Changes ----------

    public static List<Account> team() {
        return Database.call(em -> em.createQuery("SELECT a FROM Account a LEFT JOIN FETCH a.doctor WHERE a.role <> :patient ORDER BY a.role, a.username",
                Account.class).setParameter("patient", Role.PATIENT).getResultList());
    }

    public static void changePassword(SignedIn me, String oldPassword, String newPassword) {
        if (me.demo()) {
            throw Problem.forbidden("The password of a demo account cannot be changed");
        }
        Account account = Database.call(em -> em.find(Account.class, me.accountId()));
        if (!PasswordUtil.matches(oldPassword, account.getPassword())) {
            throw Problem.invalid("The old password is wrong");
        }
        setPassword(me.accountId(), newPassword);
    }

    /** Saves the new password and signs the account out everywhere. */
    private static void setPassword(int accountId, String password) {
        String hash = PasswordUtil.hash(checkPassword(password));
        Database.run(em -> {
            em.find(Account.class, accountId).setPassword(hash);
            em.createQuery("DELETE FROM SignInToken s WHERE s.account.id = :id").setParameter("id", accountId).executeUpdate();
        });
    }

    public static void delete(SignedIn me, int accountId) {
        if (me.accountId() == accountId) {
            throw Problem.invalid("You cannot delete the account you are using");
        }
        Database.run(em -> {
            Account account = em.find(Account.class, accountId);
            if (account == null || account.getRole() == Role.PATIENT) {
                throw Problem.missing("The account");
            }
            em.createQuery("DELETE FROM SignInToken s WHERE s.account.id = :id").setParameter("id", accountId).executeUpdate();
            em.remove(account);
        });
    }

    // ---------- Checks ----------

    private static Account find(EntityManager em, String username) {
        return username == null ? null : em.createQuery("SELECT a FROM Account a WHERE a.username = :username", Account.class)
                .setParameter("username", username.trim().toLowerCase(Locale.ROOT)).getResultStream().findFirst().orElse(null);
    }

    private static String checkUsername(String username) {
        String clean = username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
        if (!clean.matches("[a-z0-9._-]{3,40}")) {
            throw new Problem(400, "bad_username", "The username needs 3 to 40 English letters, numbers, dots or dashes");
        }
        return clean;
    }

    private static String checkPassword(String password) {
        if (password == null || password.length() < 8 || password.length() > 100) {
            throw new Problem(400, "bad_password", "The password needs at least 8 characters");
        }
        return password;
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
