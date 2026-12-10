package com.autolos.customer.repository;
import com.autolos.customer.domain.Customer;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
public interface CustomerRepository extends MongoRepository<Customer, String> {
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByTaxIdentifier(String taxIdentifier);
    List<Customer> findByStatusAndFirstNameContainingIgnoreCaseOrStatusAndLastNameContainingIgnoreCaseOrStatusAndEmailContainingIgnoreCase(
            com.autolos.customer.domain.CustomerStatus status1, String firstName,
            com.autolos.customer.domain.CustomerStatus status2, String lastName,
            com.autolos.customer.domain.CustomerStatus status3, String email);
}
