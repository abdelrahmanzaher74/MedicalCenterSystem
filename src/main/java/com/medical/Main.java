package com.medical;

import com.medical.util.Settings;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Files;
import java.time.Duration;
import java.time.Instant;
import org.apache.catalina.Context;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.WebResourceRoot;
import org.apache.catalina.connector.Connector;
import org.apache.catalina.core.StandardHost;
import org.apache.catalina.loader.WebappLoader;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.valves.ErrorReportValve;
import org.apache.catalina.webresources.DirResourceSet;
import org.apache.catalina.webresources.StandardRoot;
import org.apache.tomcat.util.scan.StandardJarScanFilter;

/** Starts the web server with the site in it. */
public final class Main {

    private Main() {
    }

    /** Runs in the folder that holds the pages. The port comes from the PORT setting, which hosts usually fill. */
    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(Settings.get("PORT", "8080"));
        Tomcat tomcat = start(port, new File("."), null);
        ProcessHandle.Info me = ProcessHandle.current().info();
        System.out.printf("Medical Center is ready on port %d after %.1f seconds, %.1f of them on the processor%n", port,
                Duration.between(me.startInstant().orElse(Instant.now()), Instant.now()).toMillis() / 1000.0,
                me.totalCpuDuration().orElse(Duration.ZERO).toMillis() / 1000.0);
        if (args.length > 0 && args[0].equals("--practice")) {
            int result = 0;
            try {
                practice(port);
                tomcat.stop();
            } catch (Exception e) {
                e.printStackTrace();
                result = 1; // without an exit the server's threads would keep a broken build open
            }
            System.exit(result);
        }
        tomcat.getServer().await();
    }

    /**
     * @param port    0 chooses a free one
     * @param pages   the folder with WEB-INF
     * @param classes where the compiled classes are, or null when they are in WEB-INF/classes
     */
    static Tomcat start(int port, File pages, File classes) throws LifecycleException, IOException {
        Tomcat tomcat = new Tomcat();
        tomcat.setBaseDir(Files.createTempDirectory("medical-center").toString());

        Connector connector = new Connector();
        connector.setPort(port);
        connector.setProperty("maxThreads", "20");
        connector.setProperty("minSpareThreads", "2");
        connector.setProperty("compression", "on"); // a free host counts the traffic
        connector.setProperty("compressibleMimeType", "text/html,text/css,text/javascript,application/javascript,application/json,image/svg+xml");
        tomcat.setConnector(connector);

        Context site = tomcat.addWebapp("", pages.getAbsolutePath());
        if (classes != null) {
            WebResourceRoot files = new StandardRoot(site);
            files.addPreResources(new DirResourceSet(files, "/WEB-INF/classes", classes.getAbsolutePath(), "/"));
            site.setResources(files);
        }
        // The program and the site share one copy of every class
        WebappLoader loader = new WebappLoader();
        loader.setDelegate(true);
        site.setLoader(loader);
        // Only one library has tags for the pages. Searching all of them makes the site start slower
        StandardJarScanFilter libraries = new StandardJarScanFilter();
        libraries.setDefaultPluggabilityScan(false);
        libraries.setDefaultTldScan(false);
        libraries.setTldScan("jakarta.servlet.jsp.jstl*.jar");
        site.getJarScanner().setJarScanFilter(libraries);

        ErrorReportValve quiet = new ErrorReportValve();
        quiet.setShowReport(false); // visitors never see what is inside an error
        quiet.setShowServerInfo(false);
        ((StandardHost) tomcat.getHost()).setErrorReportValveClass(null);
        tomcat.getHost().getPipeline().addValve(quiet);

        tomcat.start();
        if (!site.getState().isAvailable()) {
            tomcat.stop();
            throw new IllegalStateException("The site could not start. The reason is above");
        }
        return tomcat;
    }

    /** Opens a few pages and stops. Java saves the classes it used, and the next start is faster (see Dockerfile). */
    private static void practice(int port) throws IOException, InterruptedException {
        HttpClient visitor = HttpClient.newHttpClient();
        String site = "http://localhost:" + port;
        String login = "{\"username\":\"demo-reception\",\"password\":\"Demo123\"}";
        String token = visitor.send(HttpRequest.newBuilder(URI.create(site + "/api/v1/login"))
                .POST(HttpRequest.BodyPublishers.ofString(login)).build(), BodyHandlers.ofString()).body().split("\"")[3];
        for (String page : new String[]{"login", "dashboard", "operations", "patients", "appointments?patientId=1&doctorId=1", "assets/site.css"}) {
            int status = visitor.send(HttpRequest.newBuilder(URI.create(site + "/" + page))
                    .header("Cookie", "medical_center=" + token).build(), BodyHandlers.discarding()).statusCode();
            if (status >= 400) {
                throw new IllegalStateException("Page " + page + " answered " + status);
            }
        }
    }
}
