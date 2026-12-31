package com.medical.web;

import com.medical.model.SignedIn;
import com.medical.service.AppointmentService;
import com.medical.service.Clinic;
import com.medical.service.DemoData;
import com.medical.service.Input;
import com.medical.service.PatientService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.LocalDate;

/** All appointments of one day, and booking for a patient. */
@WebServlet("/appointments")
public class AppointmentsPage extends Page {

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        Input address = new Input(request::getParameter);
        LocalDate day = fromAddress(() -> address.optionalDate("day"), Clinic.today());
        DemoData.fillAppointments();
        request.setAttribute("day", day);
        request.setAttribute("appointments", AppointmentService.onDay(day));
        Integer patientId = fromAddress(() -> address.optionalId("patientId"), null);
        if (patientId != null) {
            request.setAttribute("patient", PatientService.open(me, patientId));
            Booking.prepare(request);
        }
        return "appointments";
    }

    @Override
    String act(HttpServletRequest request, HttpServletResponse response, Input form, SignedIn me) {
        if ("cancel".equals(form.text("action", 10))) {
            AppointmentService.cancel(me, form.id("id"));
            return "appointments?done=cancelled&day=" + form.date("day");
        }
        AppointmentService.book(me, form.id("patientId"), form.id("doctorId"), form.dateTime("time"), form.optionalId("serviceId"), form.id("methodId"));
        return "appointments?done=booked&day=" + form.dateTime("time").toLocalDate();
    }
}
