package com.medical.service;

import com.medical.util.Database;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Gets the site ready when it starts, and closes the database when it stops. */
@WebListener
public class Startup implements ServletContextListener {

    private static final Logger LOG = Logger.getLogger(Startup.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent event) {
        Database.open();
        DemoData.load();
        event.getServletContext().setAttribute("demo", DemoData.isOn());
        // Visitors do not need to wait for these
        Thread later = new Thread(() -> {
            try {
                AccountService.createFirstAdmin();
                AccountService.forgetOldSignIns();
                DemoData.fillAppointments();
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Could not finish the work after starting", e);
            }
        }, "after-start");
        later.setDaemon(true);
        later.start();
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        Database.close();
    }
}
