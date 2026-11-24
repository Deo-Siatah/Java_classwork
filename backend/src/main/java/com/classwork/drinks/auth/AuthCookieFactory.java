package com.classwork.drinks.auth;

import java.time.Duration;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
public class AuthCookieFactory {

    private final CookieProperties properties;

    public AuthCookieFactory(CookieProperties properties) {
        this.properties = properties;
    }

    public ResponseCookie session(String token, long ttlSeconds) {
        return base(token)
                .maxAge(Duration.ofSeconds(ttlSeconds))
                .build();
    }

    public ResponseCookie cleared() {
        return base("")
                .maxAge(Duration.ZERO)
                .build();
    }

    private ResponseCookie.ResponseCookieBuilder base(String value) {
        return ResponseCookie.from(JwtAuthFilter.COOKIE_NAME, value)
                .httpOnly(true)
                .secure(properties.secure())
                .sameSite(properties.sameSite() == null ? "Lax" : properties.sameSite())
                .path("/");
    }
}
