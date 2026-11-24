package com.classwork.drinks.config;

import com.classwork.drinks.web.RestAccessDeniedHandler;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import java.io.IOException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Spring Security 7 builds the {@code CsrfFilter} internally and calls its stock denied handler, which
 * sends a bodyless 403. Swapping {@code sendError(403)} for our handler keeps CSRF failures in the same
 * {@code {timestamp,status,error,message,path,details}} envelope as every other error.
 */
@Component
public class CsrfErrorBodyFilter extends OncePerRequestFilter {

    private final RestAccessDeniedHandler deniedHandler;

    public CsrfErrorBodyFilter(RestAccessDeniedHandler deniedHandler) {
        this.deniedHandler = deniedHandler;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        chain.doFilter(request, new HttpServletResponseWrapper(response) {
            @Override
            public void sendError(int status) throws IOException {
                sendError(status, null);
            }

            @Override
            public void sendError(int status, String message) throws IOException {
                if (status == HttpServletResponse.SC_FORBIDDEN) {
                    deniedHandler.handle(
                            request, this, new AccessDeniedException(message == null ? "Forbidden" : message));
                } else {
                    super.sendError(status, message);
                }
            }
        });
    }
}
