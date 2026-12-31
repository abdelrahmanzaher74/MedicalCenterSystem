package com.medical.web;

import com.medical.model.SignedIn;
import com.medical.service.BillService;
import com.medical.service.CenterService;
import com.medical.service.Input;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** One bill with its payments. It can be printed. */
@WebServlet("/bill")
public class BillPage extends Page {

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        request.setAttribute("bill", BillService.get(me, new Input(request::getParameter).id("id")));
        request.setAttribute("methods", CenterService.paymentMethods());
        return "bill";
    }

    @Override
    String act(HttpServletRequest request, HttpServletResponse response, Input form, SignedIn me) {
        int id = form.id("id");
        if ("return".equals(form.text("action", 10))) {
            BillService.giveBack(me, id, form.id("paymentId"));
            return "bill?done=returned&id=" + id;
        }
        BillService.pay(me, id, form.required("amount", form.money("amount")), form.id("methodId"));
        return "bill?done=paid&id=" + id;
    }
}
