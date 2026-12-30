package com.medical.controller;

import com.medical.model.entities.User;
import com.medical.util.PasswordUtil;
import jakarta.persistence.*;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.util.List;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    private EntityManagerFactory emf =
            com.medical.util.JpaUtil.getEntityManagerFactory();

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String username = request.getParameter("username");
        String password = request.getParameter("password");

        EntityManager em = emf.createEntityManager();

        try {
            List<User> users = em.createQuery(
                    "SELECT u FROM User u WHERE u.username = :u", User.class)
                    .setParameter("u", username)
                    .setMaxResults(1)
                    .getResultList();

            User user = users.isEmpty() ? null : users.get(0);

            if (user == null || !PasswordUtil.matches(password, user.getPassword())) {
                response.sendRedirect("login.jsp?error=1");
                return;
            }

            if (!PasswordUtil.isHashed(user.getPassword())) {
                upgradePassword(em, user, password);
            }

            HttpSession session = request.getSession();
            request.changeSessionId();
            session.setAttribute("user", user);
            session.setAttribute("role", user.getRole());

            response.sendRedirect("dashboard");
        } catch (RuntimeException e) {
            log("Login failed", e);
            response.sendRedirect("login.jsp?error=1");
        } finally {
            em.close();
        }
    }

    /** Replaces an old plain-text password with a hash. Login still works if this fails. */
    private void upgradePassword(EntityManager em, User user, String password) {
        try {
            em.getTransaction().begin();
            em.createQuery("UPDATE User u SET u.password = :p WHERE u.id = :id")
                    .setParameter("p", PasswordUtil.hash(password))
                    .setParameter("id", user.getId())
                    .executeUpdate();
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            log("Could not upgrade the stored password", e);
        }
    }
}
