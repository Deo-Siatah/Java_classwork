package com.classwork.drinks.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

class AuthApiTest extends ApiTestBase {

    @Test
    void loginWithCorrectCredentialsSetsHttpOnlyJwtCookie() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"username":"admin","password":"admin"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andReturn();

        Cookie cookie = result.getResponse().getCookie("admin_token");
        assertThat(cookie).isNotNull();
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.getValue()).isNotBlank();
        assertThat(cookie.getValue().split("\\.")).hasSize(3);
    }

    @Test
    void loginWithWrongPasswordReturns401EnvelopeWithoutBrowserChallenge() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"username":"admin","password":"nope"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("WWW-Authenticate"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.path").value("/api/auth/login"));
    }

    @Test
    void adminEndpointWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/reports/grand-total"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    @Test
    void adminEndpointRejectsGarbageToken() throws Exception {
        mockMvc.perform(get("/api/reports/grand-total")
                        .header("Authorization", "Bearer not.a.jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminEndpointAcceptsBearerToken() throws Exception {
        Cookie session = adminSession();

        mockMvc.perform(get("/api/reports/grand-total")
                        .header("Authorization", "Bearer " + session.getValue()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grandTotal").exists());
    }

    @Test
    void meReturnsTheSignedInAdmin() throws Exception {
        Cookie session = adminSession();

        mockMvc.perform(get("/api/auth/me").cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void csrfEndpointReturnsTheTokenAndSetsTheMatchingCookie() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        Cookie csrfCookie = result.getResponse().getCookie("XSRF-TOKEN");
        assertThat(csrfCookie).isNotNull();
        assertThat(result.getResponse().getContentAsString()).contains(csrfCookie.getValue());
    }

    @Test
    void logoutClearsTheCookie() throws Exception {
        Cookie session = adminSession();

        MvcResult result = mockMvc.perform(post("/api/auth/logout").cookie(session).with(csrf()))
                .andExpect(status().isOk())
                .andReturn();

        Cookie cleared = result.getResponse().getCookie("admin_token");
        assertThat(cleared).isNotNull();
        assertThat(cleared.getMaxAge()).isZero();
    }

    @Test
    void cookieAuthenticatedUnsafeRequestWithoutCsrfTokenIsForbidden() throws Exception {
        Cookie session = adminSession();

        mockMvc.perform(post("/api/inventory/restock")
                        .cookie(session)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"branchId":1,"drinkId":1,"quantity":5}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void customerEndpointsAndCatalogRemainOpen() throws Exception {
        mockMvc.perform(get("/api/branches")).andExpect(status().isOk());
        mockMvc.perform(get("/api/drinks")).andExpect(status().isOk());
        mockMvc.perform(get("/api/customers").param("phone", "0700000000"))
                .andExpect(status().isNotFound());
    }
}
