package com.medical.web;

import com.medical.model.Appointment;
import com.medical.model.Doctor;
import com.medical.model.Operation;
import com.medical.model.SignedIn;
import com.medical.service.AppointmentService;
import com.medical.service.Board;
import com.medical.service.Clinic;
import com.medical.service.DemoData;
import com.medical.service.DoctorService;
import com.medical.service.Input;
import com.medical.service.OperationService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.LocalDate;
import java.util.List;

/** A doctor's day: visits and operations on one line, and who is waiting outside. */
@WebServlet("/schedule")
public class SchedulePage extends Page {

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        LocalDate day = fromAddress(() -> new Input(request::getParameter).optionalDate("day"), Clinic.today());
        DemoData.fillAppointments();
        Doctor doctor = DoctorService.get(me.doctorId());
        List<Appointment> visits = AppointmentService.ofDoctor(doctor.getId(), day);
        List<Operation> operations = OperationService.onDay(day).stream().filter(o -> o.getDoctor().getId().equals(doctor.getId())).toList();
        request.setAttribute("day", day);
        request.setAttribute("now", Clinic.now());
        request.setAttribute("board", Board.ofDoctors(day, List.of(doctor), DoctorService.hoursOn(day), visits, operations));
        request.setAttribute("visits", visits);
        request.setAttribute("operations", operations);
        request.setAttribute("inside", visits.stream().filter(Appointment::isInside).toList());
        request.setAttribute("waiting", visits.stream().filter(Appointment::isWaiting).toList());
        return "schedule";
    }

    @Override
    String act(HttpServletRequest request, HttpServletResponse response, Input form, SignedIn me) {
        AppointmentService.call(me, form.id("id"));
        return "visit?id=" + form.id("id");
    }
}
