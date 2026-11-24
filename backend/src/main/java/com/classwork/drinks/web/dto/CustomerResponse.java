package com.classwork.drinks.web.dto;

import com.classwork.drinks.domain.Customer;

public record CustomerResponse(Integer customerId, String fullName, String phoneNumber) {

    public static CustomerResponse from(Customer customer) {
        return new CustomerResponse(
                customer.getCustomerId(), customer.getFullName(), customer.getPhoneNumber());
    }
}
