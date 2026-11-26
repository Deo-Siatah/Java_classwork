package com.classwork.drinks.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.classwork.drinks.auth.CookieProperties;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import jakarta.servlet.http.Cookie;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.DefaultCsrfToken;

class CsrfCookieConfigurationTest {

    @Test
    void productionCsrfCookieCanBeSentCrossSite() {
        CookieCsrfTokenRepository repository = new SecurityConfig()
                .csrfTokenRepository(new CookieProperties(true, "None"));
        MockHttpServletResponse response = new MockHttpServletResponse();

        repository.saveToken(
                new DefaultCsrfToken("X-XSRF-TOKEN", "_csrf", "csrf-value"),
                new MockHttpServletRequest(),
                response);

        Cookie cookie = response.getCookie("XSRF-TOKEN");
        assertThat(cookie).isNotNull();
        assertThat(cookie.getValue()).isEqualTo("csrf-value");
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.getSecure()).isTrue();
        assertThat(cookie.getPath()).isEqualTo("/");
        assertThat(cookie.getAttribute("SameSite")).isEqualTo("None");
    }
}
