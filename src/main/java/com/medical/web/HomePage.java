package com.medical.web;

import com.medical.model.SignedIn;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;

/** Sends each role to the page it works on. */
@WebServlet("/home")
public class HomePage extends Page {

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        return "redirect:" + firstPage(me);
    }

    static String firstPage(SignedIn me) {
        return switch (me.role()) {
            case PATIENT -> "my";
            case DOCTOR -> "schedule";
            case ADMIN, RECEPTION -> "dashboard";
        };
    }
}
