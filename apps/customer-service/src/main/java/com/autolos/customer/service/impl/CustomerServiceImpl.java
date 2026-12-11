package com.autolos.customer.service.impl;

import com.autolos.customer.domain.Customer;
import com.autolos.customer.domain.CustomerStatus;
import com.autolos.customer.mapper.CustomerMapper;
import com.autolos.customer.model.CustomerRequest;
import com.autolos.customer.repository.CustomerRepository;
import com.autolos.customer.service.CustomerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerMapper customerMapper;

    public Customer create(CustomerRequest request) {
        log.info("Received request to create new customer for email={} name={} {}.", request.email(), request.firstName(), request.lastName());
        try {
            ensureUnique(request);
        } catch (ResponseStatusException e) {
            log.warn("Error while creating customer: ", e);
            throw e;
        }
        return customerRepository.save(
            customerMapper.toCustomer(request)
        );
    }

    public Customer getById(String id) {
        return customerRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "The customer with the given Id could not be found!"));
    }

    public List<Customer> searchByQuery(String query) {
        if(query == null || query.isBlank() || query.length() < 2) {
            return new ArrayList<>();
        }
        return customerRepository.findByStatusAndFirstNameContainingIgnoreCaseOrStatusAndLastNameContainingIgnoreCaseOrStatusAndEmailContainingIgnoreCase(
            CustomerStatus.ACTIVE, query, CustomerStatus.ACTIVE, query, CustomerStatus.ACTIVE, query);
    }

    public Customer update(String id, CustomerRequest request) {
        Customer c = getById(id);
        try {
            ensureUnique(request);
        } catch (ResponseStatusException e) {
            log.warn("Error while updating customer: ", e);
            throw e;
        }
        return customerRepository.save(customerMapper.update(c, request));
    }

    public void deactivate(String id) {
        Customer c = getById(id);
        c.deactivate();
        customerRepository.save(c);
    }

    private void ensureUnique(@NonNull CustomerRequest r) {

        boolean existsByEmail = customerRepository.existsByEmailIgnoreCase(r.email());
        if(existsByEmail) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A customer with this email already exists!");
        }

        boolean existsByTaxIdentifier = customerRepository.existsByTaxIdentifier(r.taxIdentifier());
        if(existsByTaxIdentifier) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A customer with this tax identifier already exists!");
        }

    }
}
