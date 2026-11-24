package com.classwork.drinks.service;

import com.classwork.drinks.domain.Customer;
import com.classwork.drinks.repository.CustomerRepository;
import com.classwork.drinks.web.dto.CreateCustomerRequest;
import com.classwork.drinks.web.dto.CustomerResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CustomerService {

    private final CustomerRepository customers;

    public CustomerService(CustomerRepository customers) {
        this.customers = customers;
    }

    public CustomerResponse findByPhoneNumber(String phoneNumber) {
        return customers.findByPhoneNumber(phoneNumber)
                .map(CustomerResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Customer with phone", phoneNumber));
    }

    @Transactional
    public CustomerResponse register(CreateCustomerRequest request) {
        String phone = request.phoneNumber().trim();
        if (customers.existsByPhoneNumber(phone)) {
            throw new ConflictException("A customer with phone number " + phone + " is already registered");
        }
        Customer saved = customers.save(new Customer(request.fullName().trim(), phone));
        return CustomerResponse.from(saved);
    }
}
