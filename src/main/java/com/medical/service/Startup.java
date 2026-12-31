package com.medical.service;

import com.medical.util.Database;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.zip.CRC32;

/** Gets the site ready when it starts, and closes the database when it stops. */
@WebListener
public class Startup implements ServletContextListener {

    private static final Logger LOG = Logger.getLogger(Startup.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent event) {
        Database.open();
        DemoData.load();
        event.getServletContext().setAttribute("demo", DemoData.isOn());
        event.getServletContext().setAttribute("version", version(event.getServletContext()));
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

    /**
     * A short code that changes when the design files change. The pages put it in their addresses, so after an update a browser
     * does not mix the new pages with the old design it kept.
     */
    static String version(ServletContext site) {
        CRC32 sum = new CRC32();
        for (String file : List.of("site.css", "site.js", "icons.svg", "icon.svg")) {
            try (InputStream in = site.getResourceAsStream("/assets/" + file)) {
                sum.update(in.readAllBytes());
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return Long.toHexString(sum.getValue());
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        Database.close();
    }
}
