package com.medical.web;

import com.medical.model.SignedIn;
import com.medical.service.CenterService;
import com.medical.service.Input;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** The people who work in the center, with their salaries. Only the admin opens it. */
@WebServlet("/staff")
public class StaffPage extends Page {

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        request.setAttribute("staff", CenterService.staff());
        request.setAttribute("departments", CenterService.departments());
        request.setAttribute("editId", fromAddress(() -> new Input(request::getParameter).optionalId("edit"), null));
        return "staff";
    }

    @Override
    String act(HttpServletRequest request, HttpServletResponse response, Input form, SignedIn me) {
        if ("delete".equals(form.text("action", 10))) {
            CenterService.deleteStaff(form.id("id"));
            return "staff?done=deleted";
        }
        CenterService.saveStaff(form.optionalId("id"), new CenterService.StaffDetails(form.text("name", 60), form.required("ssn", form.ssn("ssn")),
                form.oneOf("gender", "M", "F"), form.email("email"), form.phone("phone"), form.money("salary"),
                form.optionalDate("startDate"), form.id("departmentId")));
        return "staff?done=saved";
    }
}
