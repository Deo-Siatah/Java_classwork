package com.classwork.drinks.config;

import com.classwork.drinks.auth.AdminProperties;
import com.classwork.drinks.auth.CookieProperties;
import com.classwork.drinks.auth.JwtAuthFilter;
import com.classwork.drinks.auth.JwtProperties;
import com.classwork.drinks.web.RestAccessDeniedHandler;
import com.classwork.drinks.web.RestAuthenticationEntryPoint;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.csrf.CsrfTokenRequestHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableConfigurationProperties({AdminProperties.class, JwtProperties.class, CookieProperties.class, CorsProperties.class})
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CookieCsrfTokenRepository csrfTokenRepository(CookieProperties properties) {
        CookieCsrfTokenRepository repository = new CookieCsrfTokenRepository();
        repository.setCookieCustomizer(cookie -> cookie
                .path("/")
                .secure(properties.secure())
                .sameSite(properties.sameSite() == null ? "Lax" : properties.sameSite()));
        return repository;
    }

    @Bean
    public SecurityFilterChain apiSecurity(
            HttpSecurity http,
            JwtAuthFilter jwtAuthFilter,
            CookieCsrfTokenRepository csrfTokenRepository,
            CsrfErrorBodyFilter csrfErrorBodyFilter,
            RestAuthenticationEntryPoint authenticationEntryPoint,
            RestAccessDeniedHandler accessDeniedHandler) throws Exception {
        http
                // Cookie auth means CSRF must stay on. Login is exempt because the client has no token yet.
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository)
                        .csrfTokenRequestHandler(cookieFriendlyTokenHandler())
                        // Only admin mutations ride on the auth cookie, so only they need CSRF. The open
                        // customer surface and login have no session to forge.
                        .ignoringRequestMatchers(
                                "/api/auth/login", "/api/customers", "/api/orders", "/ws-stock-alerts/**"))
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/ws-stock-alerts/**", "/actuator/health").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/health").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/branches", "/api/drinks").permitAll()
                        // exact path first: all-branch stock is admin-only, per-branch stock is public
                        .requestMatchers(HttpMethod.GET, "/api/inventory").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/inventory/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/inventory/restock").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/customers").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/customers").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/orders").permitAll()
                        .requestMatchers("/api/reports/**").hasRole("ADMIN")
                        .requestMatchers("/api/auth/me", "/api/auth/logout").hasRole("ADMIN")
                        .anyRequest().denyAll())
                // authenticate from the cookie before the CSRF filter, so a bad CSRF token is a 403 (we know
                // who you are) rather than a 401
                .addFilterBefore(jwtAuthFilter, CsrfFilter.class)
                // CsrfConfigurer does not expose the filter's denied handler in Spring Security 7, so give its
                // empty 403 the same JSON envelope as every other error
                .addFilterBefore(csrfErrorBodyFilter, CsrfFilter.class);

        return http.build();
    }

    /**
     * The default handler XOR-masks the token for form rendering, which breaks a plain cookie/header SPA
     * round-trip. A plain handler keeps {@code XSRF-TOKEN} usable verbatim as {@code X-XSRF-TOKEN}; passing
     * {@code null} as the attribute name forces the token to load, so the cookie is actually set.
     */
    private CsrfTokenRequestHandler cookieFriendlyTokenHandler() {
        CsrfTokenRequestAttributeHandler handler = new CsrfTokenRequestAttributeHandler();
        handler.setCsrfRequestAttributeName(null);
        return handler;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(CorsProperties properties) {
        List<String> origins = properties.allowedOrigins() == null || properties.allowedOrigins().isEmpty()
                ? List.of("http://localhost:5173")
                : properties.allowedOrigins();
        if (origins.contains("*")) {
            throw new IllegalStateException(
                    "CORS_ALLOWED_ORIGINS cannot be '*' when cookies are used; list explicit origins");
        }

        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(origins);
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of(
                "Authorization", "Content-Type", "X-XSRF-TOKEN", "X-Requested-With"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
