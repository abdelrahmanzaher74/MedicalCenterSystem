package com.medical.web;

import com.medical.service.AppointmentService;
import com.medical.service.CenterService;
import com.medical.service.Clinic;
import com.medical.service.DoctorService;
import com.medical.service.Input;
import com.medical.service.Slots;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;

/** The booking form. Patients and reception use the same one: pick a doctor and a day, then a free time. */
final class Booking {

    private Booking() {
    }

    static void prepare(HttpServletRequest request) {
        Input address = new Input(request::getParameter);
        Integer doctorId = Page.fromAddress(() -> address.optionalId("doctorId"), null);
        LocalDate date = Page.fromAddress(() -> address.optionalDate("date"), Clinic.today().plusDays(1));
        request.setAttribute("doctors", DoctorService.all());
        request.setAttribute("services", CenterService.services());
        request.setAttribute("methods", CenterService.paymentMethods());
        request.setAttribute("doctorId", doctorId);
        request.setAttribute("date", date);
        request.setAttribute("firstDate", Clinic.today());
        request.setAttribute("lastDate", Clinic.today().plusDays(Slots.DAYS_AHEAD));
        if (doctorId != null) {
            request.setAttribute("slots", AppointmentService.freeSlots(doctorId, date));
        }
    }
}
