package com.medical.web;

import com.medical.model.Appointment;
import com.medical.model.AppointmentStatus;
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

/** The day at a glance for reception and the admin: every doctor on one board, who is waiting, and who is still to come. */
@WebServlet("/dashboard")
public class DashboardPage extends Page {

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        DemoData.fillAppointments();
        LocalDate today = Clinic.today();
        List<Appointment> visits = AppointmentService.onDay(today).stream().filter(a -> a.getStatus() != AppointmentStatus.CANCELLED).toList();
        var operations = OperationService.onDay(today);
        request.setAttribute("today", today);
        request.setAttribute("now", Clinic.now());
        request.setAttribute("board", Board.ofDoctors(today, DoctorService.all(), DoctorService.hoursOn(today), visits, operations));
        request.setAttribute("visits", visits);
        request.setAttribute("operations", operations);
        request.setAttribute("waiting", visits.stream().filter(a -> a.isWaiting() || a.isInside()).toList());
        request.setAttribute("coming", visits.stream().filter(a -> a.getStatus() == AppointmentStatus.BOOKED && a.getArrivedAt() == null).toList());
        request.setAttribute("requests", OperationService.requests());
        return "dashboard";
    }

    @Override
    String act(HttpServletRequest request, HttpServletResponse response, Input form, SignedIn me) {
        AppointmentService.setArrived(me, form.id("id"), "arrived".equals(form.text("action", 10)));
        return "dashboard";
    }
}
