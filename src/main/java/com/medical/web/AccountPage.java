package com.medical.web;

import com.medical.model.SignedIn;
import com.medical.service.AccountService;
import com.medical.service.FrontDoor;
import com.medical.service.Input;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Your own account: change the password. */
@WebServlet("/account")
public class AccountPage extends Page {

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        return "account";
    }

    @Override
    String act(HttpServletRequest request, HttpServletResponse response, Input form, SignedIn me) {
        String password = request.getParameter("newPassword");
        AccountService.changePassword(me, request.getParameter("oldPassword"), password);
        Browser.keep(request, response, FrontDoor.signIn(Browser.address(request), me.username(), password));
        return "account?done=saved";
    }
}
