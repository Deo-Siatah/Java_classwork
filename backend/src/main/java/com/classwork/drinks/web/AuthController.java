package com.classwork.drinks.web;

import com.classwork.drinks.auth.AuthCookieFactory;
import com.classwork.drinks.auth.AuthService;
import com.classwork.drinks.auth.LoginResult;
import com.classwork.drinks.web.dto.AdminResponse;
import com.classwork.drinks.web.dto.CsrfTokenResponse;
import com.classwork.drinks.web.dto.LoginRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final String ADMIN_ROLE = "ADMIN";

    private final AuthService auth;
    private final AuthCookieFactory cookies;

    public AuthController(AuthService auth, AuthCookieFactory cookies) {
        this.auth = auth;
        this.cookies = cookies;
    }

    @PostMapping("/login")
    public AdminResponse login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        LoginResult result = auth.login(request.username(), request.password());
        setCookie(response, cookies.session(result.token(), result.expiresInSeconds()));
        return new AdminResponse(result.username(), ADMIN_ROLE, result.expiresInSeconds());
    }

    @GetMapping("/me")
    public AdminResponse me(Authentication authentication) {
        return new AdminResponse(authentication.getName(), ADMIN_ROLE, null);
    }

    @GetMapping("/csrf")
    public ResponseEntity<CsrfTokenResponse> csrf(CsrfToken csrfToken) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new CsrfTokenResponse(csrfToken.getToken()));
    }

    @PostMapping("/logout")
    public Map<String, String> logout(HttpServletResponse response) {
        setCookie(response, cookies.cleared());
        return Map.of("message", "Logged out");
    }

    private void setCookie(HttpServletResponse response, ResponseCookie cookie) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
