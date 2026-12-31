package com.medical.web;

import com.medical.model.Role;
import com.medical.model.SignedIn;
import com.medical.service.AppointmentService;
import com.medical.service.Input;
import com.medical.service.OperationService;
import com.medical.service.PatientService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** One patient's file. Reception sees contact details; diseases and notes are for doctors and the admin. */
@WebServlet("/patient")
public class PatientPage extends Page {

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        int id = new Input(request::getParameter).id("id");
        request.setAttribute("patient", PatientService.open(me, id));
        request.setAttribute("medical", me.is(Role.DOCTOR, Role.ADMIN));
        request.setAttribute("allDiseases", PatientService.allDiseases());
        request.setAttribute("visits", me.is(Role.DOCTOR)
                ? AppointmentService.ofPatientWithDoctor(id, me.doctorId()) : AppointmentService.ofPatient(id));
        request.setAttribute("operations", me.is(Role.DOCTOR)
                ? OperationService.ofPatientWithDoctor(id, me.doctorId()) : OperationService.ofPatient(id));
        request.setAttribute("lengths", OperationsPage.LENGTHS);
        return "patient";
    }

    @Override
    String act(HttpServletRequest request, HttpServletResponse response, Input form, SignedIn me) {
        int id = form.id("id");
        if ("operate".equals(form.text("action", 10))) {
            OperationsPage.ask(me, id, form);
            return "patient?done=asked&id=" + id;
        }
        PatientService.setDisease(me, id, form.id("diseaseId"), "add".equals(form.text("action", 10)));
        return "patient?done=saved&id=" + id;
    }
}
