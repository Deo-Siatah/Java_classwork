package com.classwork.drinks.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.springframework.http.MediaType;

/**
 * Writes the same error envelope from places that run outside the MVC layer (Spring Security filters), where
 * {@code @RestControllerAdvice} cannot help. Hand-rolled JSON keeps it independent of the Jackson version.
 */
public final class ApiErrorWriter {

    private ApiErrorWriter() {
    }

    public static void write(
            HttpServletResponse response,
            HttpServletRequest request,
            int status,
            String error,
            String message) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("""
                {"timestamp":"%s","status":%d,"error":"%s","message":"%s","path":"%s","details":[]}"""
                .formatted(
                        OffsetDateTime.now(ZoneOffset.UTC),
                        status,
                        escape(error),
                        escape(message),
                        escape(request.getRequestURI())));
    }

    private static String escape(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
