package com.medical.web;

import com.medical.model.SignedIn;
import com.medical.service.CenterService;
import com.medical.service.Input;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** The devices of the center. */
@WebServlet("/equipment")
public class EquipmentPage extends Page {

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        request.setAttribute("equipment", CenterService.equipment());
        request.setAttribute("editId", fromAddress(() -> new Input(request::getParameter).optionalId("edit"), null));
        return "equipment";
    }

    @Override
    String act(HttpServletRequest request, HttpServletResponse response, Input form, SignedIn me) {
        if ("delete".equals(form.text("action", 10))) {
            CenterService.deleteEquipment(form.id("id"));
            return "equipment?done=deleted";
        }
        CenterService.saveEquipment(form.optionalId("id"), new CenterService.EquipmentDetails(form.text("name", 80), form.text("model", 20),
                form.required("price", form.money("price")), form.text("interval", 15)));
        return "equipment?done=saved";
    }
}
