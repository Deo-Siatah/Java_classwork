package com.classwork.drinks.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.classwork.drinks.domain.Customer;
import com.classwork.drinks.support.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class CustomerRepositoryTest extends IntegrationTestBase {

    @Autowired
    CustomerRepository customerRepository;

    @Test
    void findsACustomerByPhoneNumber() {
        customerRepository.saveAndFlush(new Customer("Wanjiku Kamau", "0712345678"));

        assertThat(customerRepository.findByPhoneNumber("0712345678"))
                .get()
                .extracting(Customer::getFullName)
                .isEqualTo("Wanjiku Kamau");
    }

    @Test
    void reportsMissingPhoneNumbers() {
        assertThat(customerRepository.findByPhoneNumber("0700000000")).isEmpty();
        assertThat(customerRepository.existsByPhoneNumber("0700000000")).isFalse();
    }

    @Test
    void detectsADuplicatePhoneNumberBeforeInsert() {
        customerRepository.saveAndFlush(new Customer("Wanjiku Kamau", "0712345678"));

        assertThat(customerRepository.existsByPhoneNumber("0712345678")).isTrue();
    }
}
