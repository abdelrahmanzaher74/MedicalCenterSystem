package com.medical.web;

import com.medical.service.AccountService;
import com.medical.util.Settings;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.net.URI;

/** What we read from and tell the visitor's browser: the sign-in cookie, the address, and where a form came from. */
public final class Browser {

    private static final String COOKIE = "medical_center";

    private Browser() {
    }

    static String token(HttpServletRequest request) {
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if (cookie.getName().equals(COOKIE)) {
                    return cookie.getValue();
                }
            }
        }
        return null;
    }

    /** Keeps the browser signed in. JavaScript cannot read this cookie, and other sites cannot send it with a form. */
    static void keep(HttpServletRequest request, HttpServletResponse response, String token) {
        Cookie cookie = new Cookie(COOKIE, token == null ? "" : token);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setSecure(isHttps(request));
        cookie.setAttribute("SameSite", "Lax");
        cookie.setMaxAge(token == null ? 0 : (int) AccountService.SIGN_IN_LASTS.toSeconds());
        response.addCookie(cookie);
    }

    /** The host in front of the site handles https and tells us with this header. */
    static boolean isHttps(HttpServletRequest request) {
        return request.isSecure() || "https".equals(request.getHeader("X-Forwarded-Proto"));
    }

    /**
     * Who is trying, for the limit on wrong passwords. Behind a host's proxy every visitor has the proxy's address,
     * so the host's settings name the header with the real one. Do not set it when there is no such proxy.
     */
    public static String address(HttpServletRequest request) {
        String header = Settings.get("CLIENT_IP_HEADER", null);
        String address = header == null ? null : request.getHeader(header);
        return address == null || address.isBlank() ? request.getRemoteAddr() : address;
    }

    /** True when a form was sent from one of our own pages. Browsers fill these headers, and a page cannot change them. */
    static boolean isFromOurPages(HttpServletRequest request) {
        String site = request.getHeader("Sec-Fetch-Site");
        if (site != null) {
            return site.equals("same-origin");
        }
        String origin = request.getHeader("Origin");
        try {
            return origin != null && URI.create(origin).getRawAuthority() != null
                    && URI.create(origin).getRawAuthority().equalsIgnoreCase(request.getHeader("Host"));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
