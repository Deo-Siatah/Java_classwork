package com.classwork.drinks.auth;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class AuthService {

    private static final String DEFAULT_PASSWORD = "admin";

    private final AdminProperties admin;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final String encodedPassword;

    public AuthService(AdminProperties admin, JwtService jwtService, PasswordEncoder passwordEncoder) {
        if (admin.username() == null || admin.username().isBlank()
                || admin.password() == null || admin.password().isBlank()) {
            throw new IllegalStateException("ADMIN_USERNAME and ADMIN_PASSWORD must both be set");
        }
        if (DEFAULT_PASSWORD.equals(admin.password())) {
            log.warn("Admin password is still the development default. Set ADMIN_PASSWORD before deploying.");
        }
        this.admin = admin;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.encodedPassword = passwordEncoder.encode(admin.password());
    }

    public LoginResult login(String username, String password) {
        boolean usernameMatches = admin.username().equals(username);
        // Always run the hash comparison so a wrong username and a wrong password take the same time.
        boolean passwordMatches = password != null && passwordEncoder.matches(password, encodedPassword);
        if (!usernameMatches || !passwordMatches) {
            throw new BadCredentialsException("Invalid admin credentials");
        }
        return new LoginResult(
                jwtService.issue(admin.username()),
                admin.username(),
                jwtService.ttlSeconds());
    }
}
