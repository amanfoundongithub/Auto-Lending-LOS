package com.autolos.customer.service.impl;

import com.autolos.contracts.dto.ApplicantDto;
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

import java.util.*;

@Service
@Slf4j
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerMapper customerMapper;

    @Override
    public Customer resolveOrGet(ApplicantDto applicantDetails) {

        log.info("[RESOLVE_CUSTOMER_INFO] Received request to resolve or get details for customerId={}",
            applicantDetails.customerId());

        if(applicantDetails.customerId() == null) {
            log.warn("[RESOLVE_CUSTOMER_INFO] No customer information was provided, so using taxIdentifier for search.");
            Optional<Customer> resolvedCustomerByTaxId = customerRepository.findByTaxIdentifier(applicantDetails.taxId());

            if(resolvedCustomerByTaxId.isEmpty()) {
                log.info("[RESOLVE_CUSTOMER_INFO] No existing customer with current taxIdentifier. Creating new one...");
                CustomerRequest request = new CustomerRequest(
                    applicantDetails.firstName(),
                    applicantDetails.lastName(),
                    applicantDetails.email(),
                    applicantDetails.phoneNumber(),
                    applicantDetails.dateOfBirth(),
                    applicantDetails.taxId(),
                    null
                );
                Customer savedCustomer = customerRepository.save(customerMapper.toCustomer(request));
                log.info("[RESOLVE_CUSTOMER_INFO] Generated new customer with customerId={}", savedCustomer.getId());
                return savedCustomer;
            }

            Customer resolvedCustomerDoc = resolvedCustomerByTaxId.get();
            log.info("[RESOLVE_CUSTOMER_INFO] Found an existing customer with given taxIdentifier. customerId={}",
                resolvedCustomerDoc.getId());

            return updateContactInfo(resolvedCustomerDoc, applicantDetails);
        }

        Customer resolvedCustomerById = customerRepository.findById(applicantDetails.customerId())
            .orElseThrow( () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No customer found with given customerId:" + applicantDetails.customerId()));

        log.info("[RESOLVE_CUSTOMER_INFO] Found the customerId in the database.");

        if(!Objects.equals(resolvedCustomerById.getTaxIdentifier(), applicantDetails.taxId())) {
            log.warn("[RESOLVE_CUSTOMER_INFO] Customer's database taxId and given taxId differs. This could be case of fraud. Aborting.");
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The customerId has a different associated taxId. Please check the taxId before applying.");
        }

        return updateContactInfo(resolvedCustomerById, applicantDetails);
    }

    private Customer updateContactInfo(Customer customer, ApplicantDto applicantDetails) {
        String email = applicantDetails.email().trim().toLowerCase(Locale.ROOT);
        if (customer.getEmail().stream()
            .noneMatch(existing -> existing != null && existing.equalsIgnoreCase(email))) {
            customer.getEmail().add(email);
        }

        String phone = applicantDetails.phoneNumber().trim();
        if (customer.getPhoneNumber().stream()
            .noneMatch(existing -> existing != null && existing.equals(phone))) {
            customer.getPhoneNumber().add(phone);
        }

        return customerRepository.save(customer);
    }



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
