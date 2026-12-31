package com.medical.api;

import com.medical.model.AppointmentStatus;
import com.medical.model.OperationStatus;
import com.medical.model.Role;
import com.medical.model.SignedIn;
import com.medical.service.AccountService;
import com.medical.service.AppointmentService;
import com.medical.service.BillService;
import com.medical.service.Clinic;
import com.medical.service.DemoData;
import com.medical.service.DoctorService;
import com.medical.service.FrontDoor;
import com.medical.service.Input;
import com.medical.service.OperationService;
import com.medical.service.PatientService;
import com.medical.service.Problem;
import com.medical.web.Browser;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The API the Android app uses. docs/api.md lists every call.
 * The app sends its token with each call, and the token decides who is asking. Ids that belong to someone else are "not found".
 */
@WebServlet("/api/v1/*")
public class ApiServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(ApiServlet.class.getName());
    private static final Map<String, Boolean> OK = Map.of("ok", true);

    @Override
    protected void service(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        try {
            response.getWriter().write(Json.write(answer(request)));
        } catch (Problem problem) {
            fail(response, problem.status(), problem.code(), problem.getMessage());
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "API call failed: " + request.getMethod() + " " + request.getPathInfo(), e);
            fail(response, 500, "server", "Something went wrong on our side");
        }
    }

    private static void fail(HttpServletResponse response, int status, String code, String message) throws IOException {
        response.setStatus(status);
        response.getWriter().write(Json.write(new Answers.Failure(code, message)));
    }

    private Object answer(HttpServletRequest request) throws IOException {
        // "/appointments/12/cancel" becomes the call "POST appointments/#/cancel" with the id 12
        String path = request.getPathInfo() == null ? "" : request.getPathInfo().substring(1);
        List<Integer> ids = Arrays.stream(path.split("/")).filter(part -> part.matches("\\d{1,9}")).map(Integer::valueOf).toList();
        String call = request.getMethod() + " " + path.replaceAll("(?<=/)\\d{1,9}(?=/|$)", "#");
        Input address = new Input(request::getParameter);

        // Calls without a sign-in
        switch (call) {
            case "POST login" -> {
                Input body = Json.read(request);
                return newToken(FrontDoor.signIn(Browser.address(request), body.text("username", 40), body.text("password", 100)));
            }
            case "POST signup" -> {
                Input body = Json.read(request);
                return newToken(FrontDoor.signUp(Browser.address(request), body.text("name", 100), body.text("username", 40),
                        body.text("password", 100), body.phone("phone"), body.oneOf("gender", "M", "F"), body.pastDate("birthDate")));
            }
            default -> {
            }
        }

        String token = token(request);
        SignedIn me = AccountService.whoHas(token);
        if (me == null) {
            throw new Problem(401, "signed_out", "Sign in first");
        }
        return switch (call) {
            case "GET me" -> Answers.Me.of(me);
            case "POST logout" -> {
                AccountService.signOut(token);
                yield OK;
            }

            // Patient
            case "GET doctors" -> {
                only(me, Role.PATIENT);
                Map<Integer, List<Integer>> days = DoctorService.workdays();
                yield DoctorService.all().stream().map(doctor -> Answers.DoctorCard.of(doctor, days.get(doctor.getId()))).toList();
            }
            case "GET doctors/#/slots" -> {
                only(me, Role.PATIENT);
                yield AppointmentService.freeSlots(ids.get(0), address.date("date"));
            }
            case "GET appointments" -> {
                only(me, Role.PATIENT);
                DemoData.fillAppointments();
                yield AppointmentService.ofPatient(me.patientId()).stream().map(Answers.PatientVisit::of).toList();
            }
            case "POST appointments" -> {
                only(me, Role.PATIENT);
                Input body = Json.read(request);
                Integer method = body.optionalId("methodId");
                yield Map.of("id", AppointmentService.book(me, me.patientId(), body.id("doctorId"), body.dateTime("startsAt"), null,
                        method == null ? 1 : method));
            }
            case "POST appointments/#/cancel" -> {
                only(me, Role.PATIENT);
                AppointmentService.cancel(me, ids.get(0));
                yield OK;
            }
            case "GET bills" -> {
                only(me, Role.PATIENT);
                DemoData.fillAppointments();
                yield BillService.ofPatient(me.patientId()).stream().map(Answers.BillCard::of).toList();
            }

            // Both, each with their own
            case "GET operations" -> {
                only(me, Role.PATIENT, Role.DOCTOR);
                DemoData.fillAppointments();
                yield me.is(Role.DOCTOR) ? OperationService.ofDoctor(me.doctorId()).stream().map(Answers.DoctorOperation::of).toList()
                        : OperationService.ofPatient(me.patientId()).stream().filter(o -> o.getStatus() != OperationStatus.CANCELLED)
                                .map(Answers.PatientOperation::of).toList();
            }

            // Doctor
            case "GET schedule" -> {
                only(me, Role.DOCTOR);
                DemoData.fillAppointments();
                LocalDate day = address.optionalDate("date");
                yield AppointmentService.ofDoctor(me.doctorId(), day == null ? Clinic.today() : day).stream().map(Answers.DoctorVisit::of).toList();
            }
            case "POST appointments/#/result" -> {
                only(me, Role.DOCTOR);
                Input body = Json.read(request);
                String result = body.required("result", body.oneOf("result", "BOOKED", "DONE", "NO_SHOW"));
                AppointmentService.setResult(me, ids.get(0), AppointmentStatus.valueOf(result), body.optional("note", 1000));
                yield OK;
            }
            case "POST appointments/#/call" -> {
                only(me, Role.DOCTOR);
                AppointmentService.call(me, ids.get(0));
                yield OK;
            }
            case "POST appointments/#/medicines" -> {
                only(me, Role.DOCTOR);
                Input body = Json.read(request);
                AppointmentService.addMedicine(me, ids.get(0), body.text("name", 100), body.text("dose", 100), body.optional("howLong", 50));
                yield OK;
            }
            case "DELETE appointments/#/medicines/#" -> {
                only(me, Role.DOCTOR);
                AppointmentService.removeMedicine(me, ids.get(0), ids.get(1));
                yield OK;
            }
            case "POST operations" -> {
                only(me, Role.DOCTOR);
                Input body = Json.read(request);
                yield Map.of("id", OperationService.request(me, body.id("patientId"), body.text("name", 100), body.id("minutes"),
                        "true".equals(body.oneOf("urgent", "true", "false")), body.optional("note", 500)));
            }
            case "POST operations/#/cancel" -> {
                only(me, Role.DOCTOR);
                OperationService.cancel(me, ids.get(0));
                yield OK;
            }
            case "POST operations/#/start" -> {
                only(me, Role.DOCTOR);
                OperationService.start(me, ids.get(0));
                yield OK;
            }
            case "POST operations/#/finish" -> {
                only(me, Role.DOCTOR);
                OperationService.finish(me, ids.get(0), Json.read(request).optional("report", 2000));
                yield OK;
            }
            case "GET patients/#" -> {
                only(me, Role.DOCTOR);
                yield Answers.PatientFile.of(PatientService.open(me, ids.get(0)), AppointmentService.ofPatientWithDoctor(ids.get(0), me.doctorId()),
                        OperationService.ofPatientWithDoctor(ids.get(0), me.doctorId()));
            }
            case "PUT patients/#/diseases/#", "DELETE patients/#/diseases/#" -> {
                only(me, Role.DOCTOR);
                PatientService.setDisease(me, ids.get(0), ids.get(1), call.startsWith("PUT"));
                yield OK;
            }
            case "GET diseases" -> {
                only(me, Role.DOCTOR);
                yield PatientService.allDiseases().stream().map(Answers.DiseaseName::of).toList();
            }
            default -> throw Problem.missing("This address");
        };
    }

    private static Answers.Token newToken(String token) {
        return new Answers.Token(token, Answers.Me.of(AccountService.whoHas(token)));
    }

    private static void only(SignedIn me, Role... roles) {
        if (!me.is(roles)) {
            throw Problem.forbidden("Your account cannot do this");
        }
    }

    private static String token(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        return header != null && header.startsWith("Bearer ") ? header.substring(7).trim() : null;
    }
}
