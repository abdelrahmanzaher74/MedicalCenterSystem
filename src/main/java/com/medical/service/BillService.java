package com.medical.service;

import com.medical.model.Appointment;
import com.medical.model.Bill;
import com.medical.model.Operation;
import com.medical.model.Payment;
import com.medical.model.PaymentMethod;
import com.medical.model.Role;
import com.medical.model.SignedIn;
import com.medical.util.Database;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

/**
 * Bills and the money reception wrote down for them. A visit gets its bill when the patient arrives or the visit is done,
 * and an operation gets it when it has a time and a price.
 */
public final class BillService {

    private static final String WITH_NAMES = "SELECT DISTINCT b FROM Bill b JOIN FETCH b.patient LEFT JOIN FETCH b.visit v LEFT JOIN FETCH v.doctor"
            + " LEFT JOIN FETCH v.service LEFT JOIN FETCH b.operation o LEFT JOIN FETCH o.doctor LEFT JOIN FETCH b.payments p LEFT JOIN FETCH p.method ";
    private static final String PAID = "(SELECT COALESCE(SUM(y.amount), 0) FROM Payment y WHERE y.bill = b AND y.returnedAt IS NULL)";
    private static final int PAGE = 50;

    private BillService() {
    }

    // ---------- Lists ----------

    /** Bills with money left to pay, or all of them, the newest first. The text looks in the patient's name and phone. */
    public static List<Bill> search(String text, boolean onlyOpen) {
        String like = text == null ? "%" : "%" + text.strip().toLowerCase().replaceAll("[%_\\\\]", "") + "%";
        return Database.call(em -> {
            List<Integer> ids = em.createQuery("SELECT b.id FROM Bill b WHERE (LOWER(b.patient.name) LIKE :q OR b.patient.phone LIKE :q OR :q = '%')"
                            + (onlyOpen ? " AND b.amount > " + PAID : "") + " ORDER BY b.id DESC", Integer.class)
                    .setParameter("q", like).setMaxResults(PAGE).getResultList();
            return load(em, ids);
        });
    }

    public static List<Bill> ofPatient(int patientId) {
        return Database.call(em -> load(em, em.createQuery("SELECT b.id FROM Bill b WHERE b.patient.id = :id ORDER BY b.id DESC", Integer.class)
                .setParameter("id", patientId).setMaxResults(100).getResultList()));
    }

    private static List<Bill> load(EntityManager em, List<Integer> ids) {
        return ids.isEmpty() ? List.of() : em.createQuery(WITH_NAMES + "WHERE b.id IN :ids", Bill.class).setParameter("ids", ids).getResultList()
                .stream().sorted(Comparator.comparing(Bill::getId).reversed()).toList();
    }

    /** Opens one bill. A patient opens only their own. */
    public static Bill get(SignedIn me, int id) {
        return Database.call(em -> load(em, List.of(id))).stream()
                .filter(b -> me.is(Role.ADMIN, Role.RECEPTION) || me.is(Role.PATIENT) && b.getPatient().getId().equals(me.patientId()))
                .findFirst().orElseThrow(() -> Problem.missing("The bill"));
    }

    /** All the money patients still owe. */
    public static BigDecimal owed() {
        return Database.call(em -> em.createQuery("SELECT COALESCE(SUM(b.amount - " + PAID + "), 0) FROM Bill b", BigDecimal.class).getSingleResult());
    }

    // ---------- Money ----------

    public static void pay(SignedIn me, int billId, BigDecimal amount, int methodId) {
        onlyReception(me);
        Database.run(em -> {
            Bill bill = lock(em, billId);
            PaymentMethod method = em.find(PaymentMethod.class, methodId);
            if (method == null) {
                throw Problem.invalid("Choose a payment method from the list");
            }
            if (amount.signum() <= 0) {
                throw Problem.invalid("Write how much was paid");
            }
            if (amount.compareTo(bill.getLeft()) > 0) {
                throw Problem.conflict("too_much", "Only {0} is left to pay", bill.getLeft());
            }
            em.persist(new Payment(bill, amount, method, Clinic.now()));
        });
    }

    /** Marks a payment as given back to the patient, for a mistake or a cancelled operation. */
    public static void giveBack(SignedIn me, int billId, int paymentId) {
        onlyReception(me);
        Database.run(em -> {
            lock(em, billId);
            Payment payment = em.find(Payment.class, paymentId);
            if (payment == null || !payment.getBill().getId().equals(billId)) {
                throw Problem.missing("The payment");
            }
            if (payment.getReturnedAt() != null) {
                throw Problem.conflict("already_returned", "This payment was already given back");
            }
            payment.giveBack(Clinic.now());
        });
    }

    private static Bill lock(EntityManager em, int billId) {
        Bill bill = em.find(Bill.class, billId, LockModeType.PESSIMISTIC_WRITE);
        if (bill == null) {
            throw Problem.missing("The bill");
        }
        return bill;
    }

    private static void onlyReception(SignedIn me) {
        if (!me.is(Role.ADMIN, Role.RECEPTION)) {
            throw Problem.forbidden("Only reception can write down payments");
        }
    }

    // ---------- Called by visits and operations, inside their transaction ----------

    static Bill forVisit(EntityManager em, Appointment visit) {
        Bill bill = of(em, "visit", visit);
        if (bill == null) {
            bill = new Bill(visit, visit.getPrice(), Clinic.now());
            em.persist(bill);
        }
        return bill;
    }

    static Bill forOperation(EntityManager em, Operation operation) {
        Bill bill = of(em, "operation", operation);
        if (bill == null) {
            bill = new Bill(operation, Clinic.now());
            em.persist(bill);
        } else if (operation.getPrice().compareTo(bill.getPaid()) < 0) {
            throw Problem.conflict("paid", "The patient already paid {0}. Give some back before you lower the price", bill.getPaid());
        } else {
            bill.setAmount(operation.getPrice());
        }
        return bill;
    }

    /** Removes the bill of something that will not happen. With money on it, that money goes back first. */
    static void drop(EntityManager em, Object visitOrOperation) {
        Bill bill = of(em, visitOrOperation instanceof Operation ? "operation" : "visit", visitOrOperation);
        if (bill == null) {
            return;
        }
        if (bill.getPaid().signum() > 0) {
            throw Problem.conflict("paid", "This is already paid. Reception has to give the money back first");
        }
        if (bill.getPayments().isEmpty()) {
            em.remove(bill);
        } else {
            bill.setAmount(BigDecimal.ZERO); // the money that came and went stays on record
        }
    }

    private static Bill of(EntityManager em, String what, Object thing) {
        return em.createQuery("SELECT b FROM Bill b LEFT JOIN FETCH b.payments WHERE b." + what + " = :thing", Bill.class)
                .setParameter("thing", thing).getResultStream().findFirst().orElse(null);
    }
}
