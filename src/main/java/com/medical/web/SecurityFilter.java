package com.medical.web;

import static com.medical.model.Role.ADMIN;
import static com.medical.model.Role.DOCTOR;
import static com.medical.model.Role.PATIENT;
import static com.medical.model.Role.RECEPTION;

import com.medical.model.Role;
import com.medical.model.SignedIn;
import com.medical.service.AccountService;
import com.medical.util.Words;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import java.util.Set;

/** Stands in front of every page: who are you, and may your role open this? A page that is not listed is closed. */
@WebFilter("/*")
public class SecurityFilter extends HttpFilter {

    private static final Set<String> FOR_EVERYONE = Set.of("/login", "/signup", "/health", "/language");

    private static final Map<String, Set<Role>> PAGES = Map.ofEntries(
            Map.entry("/home", Set.of(Role.values())),
            Map.entry("/logout", Set.of(Role.values())),
            Map.entry("/account", Set.of(Role.values())),
            Map.entry("/my", Set.of(PATIENT)),
            Map.entry("/schedule", Set.of(DOCTOR)),
            Map.entry("/visit", Set.of(DOCTOR, PATIENT)),
            Map.entry("/operations", Set.of(ADMIN, RECEPTION, DOCTOR)),
            Map.entry("/bills", Set.of(ADMIN, RECEPTION, PATIENT)),
            Map.entry("/bill", Set.of(ADMIN, RECEPTION, PATIENT)),
            Map.entry("/patient", Set.of(ADMIN, RECEPTION, DOCTOR)),
            Map.entry("/blood", Set.of(ADMIN, RECEPTION, DOCTOR)),
            Map.entry("/dashboard", Set.of(ADMIN, RECEPTION)),
            Map.entry("/appointments", Set.of(ADMIN, RECEPTION)),
            Map.entry("/patients", Set.of(ADMIN, RECEPTION)),
            Map.entry("/doctors", Set.of(ADMIN, RECEPTION)),
            Map.entry("/staff", Set.of(ADMIN)),
            Map.entry("/equipment", Set.of(ADMIN)),
            Map.entry("/maintenance", Set.of(ADMIN)),
            Map.entry("/reports", Set.of(ADMIN)),
            Map.entry("/accounts", Set.of(ADMIN)));

    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        addHeaders(request, response);
        String path = request.getServletPath();

        if (path.startsWith("/assets/")) {
            response.setHeader("Cache-Control", "public, max-age=86400");
            chain.doFilter(request, response);
            return;
        }
        response.setHeader("Cache-Control", "no-store");
        Words.useArabic(LanguagePage.isArabic(request));
        if (path.equals("/api/v1") || path.equals("/health")) {
            chain.doFilter(request, response); // api/ApiServlet checks its own callers
            return;
        }
        if (path.isEmpty() || path.equals("/")) {
            response.sendRedirect(request.getContextPath() + "/home");
            return;
        }
        if (request.getMethod().equals("POST") && !Browser.isFromOurPages(request)) {
            response.sendError(403);
            return;
        }

        SignedIn me = AccountService.whoHas(Browser.token(request));
        request.setAttribute("me", me);
        if (FOR_EVERYONE.contains(path)) {
            chain.doFilter(request, response);
            return;
        }
        Set<Role> allowed = PAGES.get(path);
        if (allowed == null) {
            response.sendError(404);
        } else if (me == null) {
            response.sendRedirect(request.getContextPath() + "/login");
        } else if (!allowed.contains(me.role())) {
            response.sendError(403);
        } else {
            chain.doFilter(request, response);
        }
    }

    private static void addHeaders(HttpServletRequest request, HttpServletResponse response) {
        response.setHeader("Content-Security-Policy", "default-src 'none'; style-src 'self'; script-src 'self'; img-src 'self'; font-src 'self';"
                + " form-action 'self'; base-uri 'none'; frame-ancestors 'none'");
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Referrer-Policy", "same-origin");
        if (Browser.isHttps(request)) {
            response.setHeader("Strict-Transport-Security", "max-age=31536000");
        }
    }
}
