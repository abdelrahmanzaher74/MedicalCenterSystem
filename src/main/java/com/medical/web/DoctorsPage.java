package com.medical.web;

import com.medical.model.DoctorHours;
import com.medical.model.Role;
import com.medical.model.SignedIn;
import com.medical.service.CenterService;
import com.medical.service.DoctorService;
import com.medical.service.Input;
import com.medical.service.Problem;
import com.medical.util.Words;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The doctors, their prices and their hours. Reception can look; the admin can change. */
@WebServlet("/doctors")
public class DoctorsPage extends Page {

    /** The week in Egypt starts on Saturday. */
    private static final List<DayOfWeek> WEEK = List.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        request.setAttribute("doctors", DoctorService.all());
        request.setAttribute("departments", CenterService.departments());
        Map<Integer, String> week = new LinkedHashMap<>();
        WEEK.forEach(day -> week.put(day.getValue(), Words.t(day.getDisplayName(TextStyle.FULL, Locale.ENGLISH))));
        request.setAttribute("week", week);
        Integer edit = fromAddress(() -> new Input(request::getParameter).optionalId("edit"), null);
        if (edit != null) {
            request.setAttribute("editing", DoctorService.get(edit));
            Map<Integer, DoctorHours> hours = new LinkedHashMap<>();
            DoctorService.hours(edit).forEach(day -> hours.put(day.getWeekday(), day));
            request.setAttribute("hours", hours);
        }
        return "doctors";
    }

    @Override
    String act(HttpServletRequest request, HttpServletResponse response, Input form, SignedIn me) {
        if (!me.is(Role.ADMIN)) {
            throw Problem.forbidden("Only the admin can change doctors");
        }
        if ("delete".equals(form.text("action", 10))) {
            DoctorService.delete(form.id("id"));
            return "doctors?done=deleted";
        }
        List<DoctorHours> hours = new ArrayList<>();
        for (DayOfWeek day : WEEK) {
            LocalTime start = form.optionalTime("start" + day.getValue());
            LocalTime end = form.optionalTime("end" + day.getValue());
            if (start != null && end != null && start.isBefore(end)) {
                hours.add(new DoctorHours(0, day.getValue(), start, end));
            } else if (start != null || end != null) {
                throw Problem.invalid("On {0} the start must be before the end. Leave both empty for a day off", day.getDisplayName(TextStyle.FULL, Locale.ENGLISH));
            }
        }
        DoctorService.save(form.optionalId("id"), new DoctorService.Details(form.text("name", 60), form.required("ssn", form.ssn("ssn")),
                form.text("specialization", 50), form.oneOf("gender", "M", "F"), form.email("email"), form.phone("phone"),
                form.required("price", form.money("price")), form.id("departmentId")), hours);
        return "doctors?done=saved";
    }
}
