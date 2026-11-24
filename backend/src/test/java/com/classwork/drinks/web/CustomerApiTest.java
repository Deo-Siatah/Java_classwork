package com.classwork.drinks.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.classwork.drinks.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class CustomerApiTest extends ApiTestBase {

    @Autowired
    CustomerRepository customerRepository;

    @Test
    void registersANewCustomer() throws Exception {
        mockMvc.perform(post("/api/customers")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"fullName":"Wanjiku Kamau","phoneNumber":"0712345678"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").isNumber())
                .andExpect(jsonPath("$.fullName").value("Wanjiku Kamau"))
                .andExpect(jsonPath("$.phoneNumber").value("0712345678"));

        assertThat(customerRepository.existsByPhoneNumber("0712345678")).isTrue();
    }

    @Test
    void rejectsADuplicatePhoneNumberWith409() throws Exception {
        mockMvc.perform(post("/api/customers")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"fullName":"Wanjiku Kamau","phoneNumber":"0712345678"}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/customers")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"fullName":"Someone Else","phoneNumber":"0712345678"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void rejectsMissingNameWithFieldDetails() throws Exception {
        mockMvc.perform(post("/api/customers")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"fullName":"   ","phoneNumber":"0712345678"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details").isArray());
    }

    @Test
    void findsACustomerByPhoneNumber() throws Exception {
        mockMvc.perform(post("/api/customers")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"fullName":"Omar Said","phoneNumber":"0722000111"}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/customers").param("phone", "0722000111"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Omar Said"))
                .andExpect(jsonPath("$.phoneNumber").value("0722000111"));
    }

    @Test
    void unknownPhoneNumberReturns404() throws Exception {
        mockMvc.perform(get("/api/customers").param("phone", "0700000000"))
                .andExpect(status().isNotFound());
    }

    @Test
    void missingPhoneParameterReturns400() throws Exception {
        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isBadRequest());
    }
}
