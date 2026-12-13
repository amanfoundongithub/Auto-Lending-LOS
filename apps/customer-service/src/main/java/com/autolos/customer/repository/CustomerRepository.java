package com.autolos.customer.repository;

import com.autolos.customer.domain.Customer;
import java.util.List;
import java.util.Optional;

import com.autolos.customer.domain.CustomerStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * Defines customer repository to work on Spring MongoDB JPA.
 */
public interface CustomerRepository extends MongoRepository<Customer, String> {

    boolean existsByEmailIgnoreCase(String email);
    boolean existsByTaxIdentifier(String taxIdentifier);

    // Helper to find a customer based on tax identifier
    Optional<Customer> findByTaxIdentifier(String taxIdentifier);

    List<Customer> findByStatusAndFirstNameContainingIgnoreCaseOrStatusAndLastNameContainingIgnoreCaseOrStatusAndEmailContainingIgnoreCase(
        CustomerStatus status1, String firstName,
        CustomerStatus status2, String lastName,
        CustomerStatus status3, String email);

}
