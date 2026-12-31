package com.medical.web;

import com.medical.model.Appointment;
import com.medical.model.AppointmentStatus;
import com.medical.model.OperationStatus;
import com.medical.model.SignedIn;
import com.medical.service.AppointmentService;
import com.medical.service.Clinic;
import com.medical.service.DemoData;
import com.medical.service.Input;
import com.medical.service.OperationService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Comparator;
import java.util.List;

/** A patient's own appointments, and booking a new one. */
@WebServlet("/my")
public class MyPage extends Page {

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        DemoData.fillAppointments();
        List<Appointment> all = AppointmentService.ofPatient(me.patientId());
        request.setAttribute("upcoming", all.stream().filter(MyPage::isUpcoming)
                .sorted(Comparator.comparing(Appointment::getStartsAt)).toList());
        request.setAttribute("past", all.stream().filter(a -> !isUpcoming(a)).toList());
        request.setAttribute("operations", OperationService.ofPatient(me.patientId()).stream()
                .filter(o -> o.getStatus() != OperationStatus.CANCELLED).toList());
        // While the patient sits outside, the page says how many people are before them
        all.stream().filter(a -> a.isWaiting() || a.isInside()).filter(a -> a.getStartsAt().toLocalDate().equals(Clinic.today()))
                .min(Comparator.comparing(Appointment::getStartsAt)).ifPresent(visit -> {
                    request.setAttribute("inLine", visit);
                    request.setAttribute("before", AppointmentService.ahead(visit));
                });
        Booking.prepare(request);
        return "my";
    }

    private static boolean isUpcoming(Appointment appointment) {
        return appointment.getStatus() == AppointmentStatus.BOOKED
                && (appointment.getStartsAt().isAfter(Clinic.now()) || appointment.isInside() || appointment.isWaiting());
    }

    @Override
    String act(HttpServletRequest request, HttpServletResponse response, Input form, SignedIn me) {
        if ("cancel".equals(form.text("action", 10))) {
            AppointmentService.cancel(me, form.id("id"));
            return "my?done=cancelled";
        }
        AppointmentService.book(me, me.patientId(), form.id("doctorId"), form.dateTime("time"), null, form.id("methodId"));
        return "my?done=booked";
    }
}
