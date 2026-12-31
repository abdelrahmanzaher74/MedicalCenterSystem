package com.medical.web;

import com.medical.model.AppointmentStatus;
import com.medical.model.SignedIn;
import com.medical.service.AppointmentService;
import com.medical.service.Clinic;
import com.medical.service.DemoData;
import com.medical.service.Input;
import com.medical.service.Problem;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.LocalDate;

/** A doctor's day: who is coming, who came, and a note for each visit. */
@WebServlet("/schedule")
public class SchedulePage extends Page {

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        LocalDate day = fromAddress(() -> new Input(request::getParameter).optionalDate("day"), Clinic.today());
        DemoData.fillAppointments();
        request.setAttribute("day", day);
        request.setAttribute("canFinish", !day.isAfter(Clinic.today()));
        request.setAttribute("appointments", AppointmentService.ofDoctor(me.doctorId(), day));
        return "schedule";
    }

    @Override
    String act(HttpServletRequest request, HttpServletResponse response, Input form, SignedIn me) {
        String result = form.oneOf("result", "BOOKED", "DONE", "NO_SHOW");
        if (result == null) {
            throw Problem.invalid("Choose whether the patient came");
        }
        AppointmentService.setResult(me, form.id("id"), AppointmentStatus.valueOf(result), form.optional("note", 1000));
        return "schedule?done=saved&day=" + form.date("day");
    }
}
