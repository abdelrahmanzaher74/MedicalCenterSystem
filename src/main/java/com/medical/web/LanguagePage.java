package com.medical.web;

import com.medical.model.SignedIn;
import com.medical.service.Input;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Locale;

/** The button that changes between English and Arabic. The choice stays in a cookie on that browser. */
@WebServlet("/language")
public class LanguagePage extends Page {

    private static final String COOKIE = "language";

    @Override
    String show(HttpServletRequest request, SignedIn me) {
        return "redirect:home";
    }

    @Override
    String act(HttpServletRequest request, HttpServletResponse response, Input form, SignedIn me) {
        Cookie cookie = new Cookie(COOKIE, "ar".equals(form.oneOf("to", "ar", "en")) ? "ar" : "en");
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setSecure(Browser.isHttps(request));
        cookie.setAttribute("SameSite", "Lax");
        cookie.setMaxAge(365 * 24 * 3600);
        response.addCookie(cookie);
        // Back to the page the button was on, and never to another site
        String back = form.optional("back", 300);
        return back != null && back.matches("[a-z]+(\\?[^\\r\\n]*)?") ? back : "home";
    }

    /** What the visitor chose, or else the first language of their browser. */
    static boolean isArabic(HttpServletRequest request) {
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if (cookie.getName().equals(COOKIE)) {
                    return cookie.getValue().equals("ar");
                }
            }
        }
        String accepts = request.getHeader("Accept-Language");
        return accepts != null && accepts.strip().toLowerCase(Locale.ROOT).startsWith("ar");
    }
}
