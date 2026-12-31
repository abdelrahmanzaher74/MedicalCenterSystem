package com.medical.web;

import com.medical.model.SignedIn;
import com.medical.service.AccountService;
import com.medical.service.Input;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Closes the sign-in here and in the database. */
@WebServlet("/logout")
public class LogoutPage extends Page {

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        return "redirect:home";
    }

    @Override
    String act(HttpServletRequest request, HttpServletResponse response, Input form, SignedIn me) {
        AccountService.signOut(Browser.token(request));
        Browser.keep(request, response, null);
        return "login";
    }
}
