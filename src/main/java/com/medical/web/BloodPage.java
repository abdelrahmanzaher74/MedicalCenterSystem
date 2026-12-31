package com.medical.web;

import com.medical.model.SignedIn;
import com.medical.service.CenterService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;

/** Which blood type can give to which. */
@WebServlet("/blood")
public class BloodPage extends Page {

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        request.setAttribute("bloodTypes", CenterService.bloodTypes());
        return "blood";
    }
}
