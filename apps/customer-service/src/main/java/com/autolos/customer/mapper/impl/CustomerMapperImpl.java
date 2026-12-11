package com.autolos.customer.mapper.impl;

import com.autolos.customer.domain.Customer;
import com.autolos.customer.mapper.CustomerMapper;
import com.autolos.customer.model.CustomerRequest;
import org.springframework.stereotype.Component;

@Component
public class CustomerMapperImpl implements CustomerMapper {

    @Override
    public Customer toCustomer(CustomerRequest request) {
        Customer customer = new Customer();
        updateCustomer(customer, request);
        return customer;
    }

    private void updateCustomer(Customer customer, CustomerRequest request) {
        customer.update(
            request.firstName(),
            request.lastName(),
            request.email(),
            request.phoneNumber(),
            request.dateOfBirth() == null ? null : request.dateOfBirth().toString(),
            request.taxIdentifier(),
            request.address()
        );
    }

    @Override
    public Customer update(Customer existing, CustomerRequest updateRequest) {
        updateCustomer(existing, updateRequest);
        return existing;
    }
}
