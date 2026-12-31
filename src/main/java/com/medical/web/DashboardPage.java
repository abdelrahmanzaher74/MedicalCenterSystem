package com.medical.web;

import com.medical.model.SignedIn;
import com.medical.service.AppointmentService;
import com.medical.service.Clinic;
import com.medical.service.DemoData;
import com.medical.service.ReportService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;

/** The day at a glance, for reception and the admin. */
@WebServlet("/dashboard")
public class DashboardPage extends Page {

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        DemoData.fillAppointments();
        request.setAttribute("today", Clinic.today());
        request.setAttribute("totals", ReportService.totals());
        request.setAttribute("appointments", AppointmentService.onDay(Clinic.today()));
        request.setAttribute("perDay", ReportService.visitsPerDay(Clinic.today()));
        return "dashboard";
    }
}
