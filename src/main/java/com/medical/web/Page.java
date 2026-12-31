package com.medical.web;

import com.medical.model.SignedIn;
import com.medical.service.Input;
import com.medical.service.Problem;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import java.util.function.Supplier;

/**
 * What every page has in common. A page fills the request in show(), and does the work of its forms in act().
 * When a form has a mistake, the same page comes back with the message and with what the person typed.
 */
abstract class Page extends HttpServlet {

    /** Prepares the page and returns the name of its JSP file. */
    abstract String show(HttpServletRequest request, SignedIn me);

    /** Does what the form asked for and returns the address to open next. */
    String act(HttpServletRequest request, HttpServletResponse response, Input form, SignedIn me) {
        throw new Problem(405, "not_allowed", "This page has no form");
    }

    @Override
    protected final void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String page;
        try {
            page = show(request, me(request));
        } catch (Problem problem) {
            response.sendError(problem.status(), problem.translated());
            return;
        }
        if (page.startsWith("redirect:")) {
            response.sendRedirect(page.substring("redirect:".length()));
            return;
        }
        request.getRequestDispatcher("/WEB-INF/pages/" + page + ".jsp").forward(request, response);
    }

    @Override
    protected final void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        SignedIn me = me(request);
        String next;
        try {
            if (me != null && !me.mayChange() && !Set.of("/logout", "/language").contains(request.getServletPath())) {
                throw Problem.forbidden("The demo admin can look at everything but cannot change it");
            }
            if (me != null && !me.mayDelete() && "delete".equals(request.getParameter("action"))) {
                throw Problem.forbidden("Demo accounts cannot delete, so the next visitor finds the demo complete");
            }
            next = act(request, response, new Input(request::getParameter), me);
        } catch (Problem problem) {
            request.setAttribute("problem", problem.translated());
            response.setStatus(problem.status());
            doGet(request, response);
            return;
        }
        response.sendRedirect(next);
    }

    static SignedIn me(HttpServletRequest request) {
        return (SignedIn) request.getAttribute("me");
    }

    /** Reads a value from the address of the page, like ?edit=5. A wrong value counts as missing. */
    static <T> T fromAddress(Supplier<T> read, T fallback) {
        try {
            T value = read.get();
            return value == null ? fallback : value;
        } catch (Problem ignored) {
            return fallback;
        }
    }
}
