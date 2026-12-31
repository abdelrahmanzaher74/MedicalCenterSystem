package com.medical.web;

import com.medical.model.SignedIn;
import com.medical.service.FrontDoor;
import com.medical.service.Input;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Signs in, also with one of the demo accounts. */
@WebServlet("/login")
public class LoginPage extends Page {

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        return me != null ? "redirect:home" : "login";
    }

    @Override
    String act(HttpServletRequest request, HttpServletResponse response, Input form, SignedIn me) {
        String token = FrontDoor.signIn(Browser.address(request), request.getParameter("username"), request.getParameter("password"));
        Browser.keep(request, response, token);
        return "home";
    }
}
