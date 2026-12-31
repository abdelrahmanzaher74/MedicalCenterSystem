package com.medical.web;

import com.medical.model.Role;
import com.medical.model.SignedIn;
import com.medical.service.AccountService;
import com.medical.service.DemoData;
import com.medical.service.DoctorService;
import com.medical.service.Input;
import com.medical.service.Problem;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Accounts for reception, doctors and admins. The demo admin does not see the real names. */
@WebServlet("/accounts")
public class AccountsPage extends Page {

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        if (me.demo()) {
            throw Problem.forbidden("The demo admin cannot open the accounts");
        }
        request.setAttribute("accounts", AccountService.team());
        request.setAttribute("doctors", DoctorService.all());
        return "accounts";
    }

    @Override
    String act(HttpServletRequest request, HttpServletResponse response, Input form, SignedIn me) {
        switch (form.text("action", 10)) {
            case "delete" -> {
                AccountService.delete(me, form.id("id"));
                return "accounts?done=deleted";
            }
            case "reset" -> {
                DemoData.reset();
                return "accounts?done=reset";
            }
            default -> {
                String role = form.required("role", form.oneOf("role", "RECEPTION", "DOCTOR", "ADMIN"));
                AccountService.create(form.text("username", 40), request.getParameter("password"), Role.valueOf(role), form.optionalId("doctorId"));
                return "accounts?done=saved";
            }
        }
    }
}
