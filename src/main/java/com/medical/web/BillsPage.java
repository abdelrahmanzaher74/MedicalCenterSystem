package com.medical.web;

import com.medical.model.Role;
import com.medical.model.SignedIn;
import com.medical.service.BillService;
import com.medical.service.DemoData;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;

/** The bills: reception finds who still has to pay, and a patient sees their own. */
@WebServlet("/bills")
public class BillsPage extends Page {

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        DemoData.fillAppointments();
        if (me.is(Role.PATIENT)) {
            request.setAttribute("bills", BillService.ofPatient(me.patientId()));
            return "bills";
        }
        boolean all = "all".equals(request.getParameter("show"));
        request.setAttribute("all", all);
        request.setAttribute("bills", BillService.search(request.getParameter("q"), !all));
        request.setAttribute("owed", BillService.owed());
        return "bills";
    }
}
