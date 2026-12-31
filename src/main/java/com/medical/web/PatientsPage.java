package com.medical.web;

import com.medical.model.SignedIn;
import com.medical.service.CenterService;
import com.medical.service.Input;
import com.medical.service.PatientService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Search, add, change and delete patients. */
@WebServlet("/patients")
public class PatientsPage extends Page {

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        Input address = new Input(request::getParameter);
        request.setAttribute("patients", PatientService.search(request.getParameter("q")));
        request.setAttribute("bloodTypes", CenterService.bloodTypes());
        Integer edit = fromAddress(() -> address.optionalId("edit"), null);
        if (edit != null) {
            request.setAttribute("editing", PatientService.open(me, edit));
        }
        return "patients";
    }

    @Override
    String act(HttpServletRequest request, HttpServletResponse response, Input form, SignedIn me) {
        if ("delete".equals(form.text("action", 10))) {
            PatientService.delete(form.id("id"));
            return "patients?done=deleted";
        }
        int id = PatientService.save(form.optionalId("id"), new PatientService.Details(form.text("name", 100), form.ssn("ssn"),
                form.email("email"), form.phone("phone"), form.oneOf("gender", "M", "F"),
                form.oneOf("maritalStatus", "Single", "Married", "Divorced", "Widowed"), form.pastDate("birthDate"),
                form.optional("address", 300), form.optionalId("bloodTypeId")));
        return "patient?done=saved&id=" + id;
    }
}
