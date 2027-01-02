package com.autolos.customer.repository;

import com.autolos.customer.domain.Customer;
import java.util.List;
import java.util.Optional;

import com.autolos.customer.domain.CustomerStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

/**
 * Defines customer repository to work on Spring MongoDB JPA.
 */
public interface CustomerRepository extends MongoRepository<Customer, String> {

    boolean existsByEmailIgnoreCase(String email);
    boolean existsByTaxIdentifier(String taxIdentifier);

    // Helper to find a customer based on tax identifier
    Optional<Customer> findByTaxIdentifier(String taxIdentifier);

    Optional<Customer> findByTaxIdentifierIgnoreCase(String taxIdentifier);

    @Query("{ 'phoneNumber': ?0, 'dateOfBirth': ?1 }")
    List<Customer> findCandidatesByPhoneAndDateOfBirth(String phoneNumber, String dateOfBirth);

    @Query("{ 'relationships.relatedToCustomerId': ?0 }")
    List<Customer> findByRelationshipToCustomerId(String customerId);


    @Query("{ 'status': ?0, " +
        "  '$or': [ " +
        "    { '_id': ?1 }, " +
        "    { 'taxIdentifier': { '$regex': ?1, '$options': 'i' } }, " +
        "    { 'firstName': { '$regex': ?1, '$options': 'i' } }, " +
        "    { 'lastName': { '$regex': ?1, '$options': 'i' } }, " +
        "    { 'normalizedLastName': { '$regex': ?1, '$options': 'i' } }, " +
        "    { 'email': { '$regex': ?1, '$options': 'i' } }, " +
        "    { 'phoneNumber': { '$regex': ?1, '$options': 'i' } } " +
        "  ] " +
        "}")
    List<Customer> searchCustomersByStatus(CustomerStatus status, String searchTerm);

}
