package com.medical.web;

import com.medical.model.SignedIn;
import com.medical.service.BillService;
import com.medical.service.Clinic;
import com.medical.service.ReportService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;

/** Charts for the admin. */
@WebServlet("/reports")
public class ReportsPage extends Page {

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        request.setAttribute("totals", ReportService.totals());
        request.setAttribute("perDay", ReportService.visitsPerDay(Clinic.today()));
        request.setAttribute("perDoctor", ReportService.visitsPerDoctor());
        request.setAttribute("diseases", ReportService.commonDiseases());
        request.setAttribute("commonOperations", ReportService.commonOperations());
        request.setAttribute("income", ReportService.income(Clinic.today()));
        request.setAttribute("incomePerDoctor", ReportService.incomePerDoctor(Clinic.today()));
        request.setAttribute("owed", BillService.owed());
        return "reports";
    }
}
