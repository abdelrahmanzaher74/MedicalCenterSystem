package com.medical.web;

import com.medical.model.SignedIn;
import com.medical.service.CenterService;
import com.medical.service.Input;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Repairs and checks of the devices. */
@WebServlet("/maintenance")
public class MaintenancePage extends Page {

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        request.setAttribute("maintenance", CenterService.maintenance());
        request.setAttribute("equipment", CenterService.equipment());
        request.setAttribute("companies", CenterService.companies());
        request.setAttribute("editId", fromAddress(() -> new Input(request::getParameter).optionalId("edit"), null));
        return "maintenance";
    }

    @Override
    String act(HttpServletRequest request, HttpServletResponse response, Input form, SignedIn me) {
        if ("delete".equals(form.text("action", 10))) {
            CenterService.deleteMaintenance(form.id("id"));
            return "maintenance?done=deleted";
        }
        String status = form.required("status", form.oneOf("status", "Pending", "Completed"));
        CenterService.saveMaintenance(form.optionalId("id"), new CenterService.MaintenanceDetails(form.date("date"),
                form.required("cost", form.money("cost")), form.text("type", 15), status, form.id("equipmentId"), form.id("companyId")));
        return "maintenance?done=saved";
    }
}
