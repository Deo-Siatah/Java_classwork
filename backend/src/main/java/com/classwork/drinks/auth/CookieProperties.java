package com.classwork.drinks.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code app.cookie.secure} must be true in production, where the frontend and API are different sites and
 * the cookie requires {@code SameSite=None}; browsers reject that without Secure.
 */
@ConfigurationProperties(prefix = "app.cookie")
public record CookieProperties(boolean secure, String sameSite) {
}
