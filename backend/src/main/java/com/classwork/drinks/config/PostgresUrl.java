package com.classwork.drinks.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * Neon (and most Postgres providers) hand out libpq-style URLs:
 * {@code postgresql://user:pass@host:5432/db?sslmode=require}.
 * JDBC needs {@code jdbc:postgresql://host:5432/db?sslmode=require} plus separate credentials.
 */
public final class PostgresUrl {

    private static final String JDBC_PREFIX = "jdbc:postgresql://";

    private PostgresUrl() {
    }

    public record Parsed(String jdbcUrl, String username, String password) {
    }

    public static Parsed parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Database URL is empty. Set DATABASE_URL (or DATABASE_URL_TEST).");
        }

        String url = raw.trim();
        if (url.startsWith(JDBC_PREFIX)) {
            return new Parsed(url, null, null);
        }
        if (!url.startsWith("postgresql://") && !url.startsWith("postgres://")) {
            throw new IllegalArgumentException("Unsupported database URL scheme: " + url);
        }

        URI uri;
        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Malformed database URL: " + ex.getMessage(), ex);
        }

        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException("Database URL has no host: " + url);
        }

        StringBuilder jdbcUrl = new StringBuilder(JDBC_PREFIX).append(host);
        if (uri.getPort() != -1) {
            jdbcUrl.append(':').append(uri.getPort());
        }
        if (uri.getRawPath() != null) {
            jdbcUrl.append(uri.getRawPath());
        }
        if (uri.getRawQuery() != null) {
            jdbcUrl.append('?').append(uri.getRawQuery());
        }

        String username = null;
        String password = null;
        String userInfo = uri.getRawUserInfo();
        if (userInfo != null && !userInfo.isBlank()) {
            int separator = userInfo.indexOf(':');
            if (separator < 0) {
                username = decode(userInfo);
            } else {
                username = decode(userInfo.substring(0, separator));
                password = decode(userInfo.substring(separator + 1));
            }
        }

        return new Parsed(jdbcUrl.toString(), username, password);
    }

    private static String decode(String value) {
        // '+' is a literal character in a password, not a space.
        return URLDecoder.decode(value.replace("+", "%2B"), StandardCharsets.UTF_8);
    }
}
