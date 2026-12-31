package com.medical.util;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * Turns the address a database host gives (postgresql://user:password@host/name?sslmode=require)
 * into what Java's PostgreSQL driver needs.
 */
public record DatabaseAddress(String jdbcUrl, String user, String password) {

    public static DatabaseAddress parse(String address) {
        if (address.startsWith("jdbc:")) {
            return new DatabaseAddress(address, Settings.get("DATABASE_USER", null), Settings.get("DATABASE_PASSWORD", null));
        }
        URI uri;
        try {
            uri = URI.create(address);
        } catch (IllegalArgumentException e) {
            // The original message would print the password in the logs
            throw new IllegalStateException("DATABASE_URL is not a valid database address");
        }
        String login = uri.getRawUserInfo();
        if (uri.getScheme() == null || !uri.getScheme().startsWith("postgres") || uri.getHost() == null
                || login == null || !login.contains(":")) {
            throw new IllegalStateException("DATABASE_URL must look like postgresql://user:password@host/name");
        }
        int colon = login.indexOf(':');
        String query = uri.getRawQuery() == null ? "" : uri.getRawQuery();

        StringBuilder url = new StringBuilder("jdbc:postgresql://").append(uri.getHost());
        if (uri.getPort() > 0) {
            url.append(':').append(uri.getPort());
        }
        // Hosts often put a connection pooler in front of the database, and it does not keep prepared statements
        url.append(uri.getRawPath()).append("?prepareThreshold=0");
        if (query.contains("sslmode=require") || query.contains("sslmode=verify")) {
            // "require" alone would encrypt the connection without checking who is on the other side
            url.append("&sslmode=verify-full&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory");
        }
        return new DatabaseAddress(url.toString(), decode(login.substring(0, colon)), decode(login.substring(colon + 1)));
    }

    private static String decode(String text) {
        return URLDecoder.decode(text.replace("+", "%2B"), StandardCharsets.UTF_8);
    }

    /** Never prints the password. */
    @Override
    public String toString() {
        return "DatabaseAddress[" + jdbcUrl.replaceAll("\\?.*", "") + "]";
    }
}
