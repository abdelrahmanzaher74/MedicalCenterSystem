package com.medical.web;

import com.medical.model.Appointment;
import com.medical.model.AppointmentStatus;
import com.medical.model.Role;
import com.medical.model.SignedIn;
import com.medical.service.AppointmentService;
import com.medical.service.Clinic;
import com.medical.service.Input;
import com.medical.service.PatientService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** One visit. The doctor writes the medicines and the note here, and the patient reads and prints the medicines. */
@WebServlet("/visit")
public class VisitPage extends Page {

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        Appointment visit = AppointmentService.open(me, new Input(request::getParameter).id("id"));
        request.setAttribute("visit", visit);
        if (me.is(Role.PATIENT) || request.getParameter("print") != null) {
            return "prescription";
        }
        request.setAttribute("patient", PatientService.open(me, visit.getPatient().getId()));
        request.setAttribute("canWrite", !visit.getStartsAt().toLocalDate().isAfter(Clinic.today())
                && visit.getStatus() != AppointmentStatus.CANCELLED && visit.getStatus() != AppointmentStatus.NO_SHOW);
        request.setAttribute("lengths", OperationsPage.LENGTHS);
        return "visit";
    }

    @Override
    String act(HttpServletRequest request, HttpServletResponse response, Input form, SignedIn me) {
        int id = form.id("id");
        String action = form.text("action", 20);
        Appointment visit = AppointmentService.open(me, id);
        String today = "schedule?done=saved&day=" + visit.getStartsAt().toLocalDate();
        if (action.equals("operate")) {
            OperationsPage.ask(me, visit.getPatient().getId(), form);
            return "visit?done=asked&id=" + id;
        }
        if (action.equals("back")) {
            AppointmentService.setResult(me, id, AppointmentStatus.BOOKED, visit.getNote());
            return "visit?done=saved&id=" + id;
        }
        String note = form.optional("note", 1000);
        if (action.equals("NO_SHOW")) {
            AppointmentService.setResult(me, id, AppointmentStatus.NO_SHOW, note);
            return today;
        }
        // Whatever button the doctor pressed, a medicine or a note that is already typed gets saved too
        if (action.startsWith("remove-")) {
            AppointmentService.removeMedicine(me, id, new Input(field -> action.substring("remove-".length())).id("medicine"));
        }
        if (action.equals("medicine") || form.optional("medicineName", 100) != null) {
            AppointmentService.addMedicine(me, id, form.text("medicineName", 100), form.text("dose", 100), form.optional("howLong", 50));
        }
        boolean done = action.equals("DONE");
        AppointmentService.setResult(me, id, done ? AppointmentStatus.DONE : visit.getStatus(), note);
        return done ? today : "visit?done=saved&id=" + id;
    }
}
