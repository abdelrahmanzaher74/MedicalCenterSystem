package com.medical.controller;

import com.medical.model.entities.User;
import com.medical.util.PasswordUtil;
import jakarta.persistence.*;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;

@WebServlet("/signup")
public class SignupServlet extends HttpServlet {

    private EntityManagerFactory emf =
            com.medical.util.JpaUtil.getEntityManagerFactory();

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String username = request.getParameter("username");
        String password = request.getParameter("password");

        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            response.sendRedirect("signup.jsp?error=1");
            return;
        }

        EntityManager em = emf.createEntityManager();

        try {
            em.getTransaction().begin();

            User u = new User();
            u.setUsername(username);
            u.setPassword(PasswordUtil.hash(password));

            // 👇 default role
            u.setRole("staff");

            em.persist(u);

            em.getTransaction().commit();

            response.sendRedirect("login.jsp");

        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            log("Signup failed", e);
            response.sendRedirect("signup.jsp?error=1");
        } finally {
            em.close();
        }
    }
}