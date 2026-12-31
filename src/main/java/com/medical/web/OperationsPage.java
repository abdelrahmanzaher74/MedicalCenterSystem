package com.medical.web;

import com.medical.model.DoctorHours;
import com.medical.model.Operation;
import com.medical.model.OperationStatus;
import com.medical.model.Role;
import com.medical.model.SignedIn;
import com.medical.service.Board;
import com.medical.service.Clinic;
import com.medical.service.DemoData;
import com.medical.service.DoctorService;
import com.medical.service.Input;
import com.medical.service.OperationService;
import com.medical.service.PatientService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.IntStream;

/** Reception plans the operating rooms of a day here, and a doctor finds the operations they asked for and do. */
@WebServlet("/operations")
public class OperationsPage extends Page {

    static final List<Integer> LENGTHS = List.of(30, 60, 90, 120, 150, 180, 240, 300, 360, 480, 600, 720);
    private static final List<LocalTime> TIMES = IntStream.range(0, 48).mapToObj(half -> LocalTime.of(half / 2, half % 2 * 30)).toList();

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        DemoData.fillAppointments();
        if (me.is(Role.DOCTOR)) {
            List<Operation> all = OperationService.ofDoctor(me.doctorId());
            request.setAttribute("requests", all.stream().filter(o -> o.getStatus() == OperationStatus.REQUESTED).toList());
            request.setAttribute("ahead", all.stream().filter(o -> o.getStatus() == OperationStatus.PLANNED || o.getStatus() == OperationStatus.RUNNING)
                    .sorted((a, b) -> a.getStartsAt().compareTo(b.getStartsAt())).toList());
            request.setAttribute("past", all.stream().filter(o -> o.getStatus() == OperationStatus.DONE).toList());
            request.setAttribute("today", Clinic.today());
            return "my-operations";
        }

        Input address = new Input(request::getParameter);
        Integer plan = fromAddress(() -> address.optionalId("plan"), null);
        Integer patientId = fromAddress(() -> address.optionalId("patientId"), null);
        Operation planning = plan == null ? null : OperationService.get(plan);
        LocalDate first = planning == null || planning.getStartsAt() == null ? Clinic.today() : planning.getStartsAt().toLocalDate();
        LocalDate day = fromAddress(() -> address.optionalDate("day"), first);
        List<Operation> operations = OperationService.onDay(day);
        request.setAttribute("day", day);
        request.setAttribute("now", Clinic.now());
        request.setAttribute("operations", operations);
        request.setAttribute("rooms", OperationService.rooms());
        request.setAttribute("board", Board.ofRooms(day, OperationService.rooms(), operations, Clinic.now(), planning));
        request.setAttribute("requests", OperationService.requests());
        request.setAttribute("planning", planning);
        request.setAttribute("lengths", LENGTHS);
        request.setAttribute("times", TIMES);
        request.setAttribute("firstDate", Clinic.today());
        request.setAttribute("lastDate", Clinic.today().plusDays(OperationService.DAYS_AHEAD));
        if (planning != null) {
            DoctorHours clinic = DoctorService.hoursOn(day).get(planning.getDoctor().getId());
            if (clinic != null) {
                request.setAttribute("clinic", Format.time(day.atTime(clinic.getStart())) + " - " + Format.time(day.atTime(clinic.getEnd())));
            }
        } else if (patientId != null) {
            request.setAttribute("patient", PatientService.open(me, patientId));
            request.setAttribute("doctors", DoctorService.all());
        }
        // Keeps what is being planned while reception looks at other days or picks a place on the board
        request.setAttribute("keep", planning != null ? "&plan=" + planning.getId() : patientId != null ? "&patientId=" + patientId : "");
        return "operations";
    }

    /** The form where a doctor asks for an operation. It stands on two pages. */
    static void ask(SignedIn me, int patientId, Input form) {
        OperationService.request(me, patientId, form.text("operationName", 100), form.id("minutes"), form.optional("urgent", 5) != null,
                form.optional("requestNote", 500));
    }

    @Override
    String act(HttpServletRequest request, HttpServletResponse response, Input form, SignedIn me) {
        String action = form.text("action", 10);
        if (action.equals("cancel")) {
            OperationService.cancel(me, form.id("id"));
            LocalDate day = form.optionalDate("day");
            return "operations?done=operationCancelled" + (day == null ? "" : "&day=" + day);
        }
        if (action.equals("start")) {
            OperationService.start(me, form.id("id"));
            return "operations?done=started";
        }
        if (action.equals("finish")) {
            OperationService.finish(me, form.id("id"), form.optional("report", 2000));
            return "operations?done=saved";
        }
        LocalDate day = form.date("day");
        OperationService.Plan plan = new OperationService.Plan(day.atTime(form.required("at", form.optionalTime("at"))), form.id("minutes"), form.id("roomId"),
                form.required("price", form.money("price")), form.optional("instructions", 500));
        Integer id = form.optionalId("plan");
        if (id != null) {
            OperationService.plan(me, id, plan);
        } else {
            OperationService.planNew(me, form.id("patientId"), form.id("doctorId"), form.text("operationName", 100), form.optional("urgent", 5) != null, plan);
        }
        return "operations?done=planned&day=" + day;
    }
}
