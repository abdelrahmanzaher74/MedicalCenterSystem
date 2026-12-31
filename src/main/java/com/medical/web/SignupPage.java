package com.medical.web;

import com.medical.model.SignedIn;
import com.medical.service.FrontDoor;
import com.medical.service.Input;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Opens an account for a new patient. */
@WebServlet("/signup")
public class SignupPage extends Page {

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        return me != null ? "redirect:home" : "signup";
    }

    @Override
    String act(HttpServletRequest request, HttpServletResponse response, Input form, SignedIn me) {
        String token = FrontDoor.signUp(Browser.address(request), form.text("name", 100), form.text("username", 40),
                request.getParameter("password"), form.phone("phone"), form.oneOf("gender", "M", "F"), form.pastDate("birthDate"));
        Browser.keep(request, response, token);
        return "home";
    }
}
