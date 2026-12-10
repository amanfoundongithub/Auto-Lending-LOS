package com.autolos.customer.service;

import com.autolos.customer.domain.Customer;
import com.autolos.customer.domain.CustomerStatus;
import com.autolos.customer.model.CustomerRequest;
import com.autolos.customer.repository.CustomerRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CustomerService {
    private final CustomerRepository repository;
    public CustomerService(CustomerRepository repository) { this.repository = repository; }
    public Customer create(CustomerRequest request) {
        ensureUnique(request, null);
        Customer customer = new Customer(); customer.initialize(); apply(customer, request);
        return repository.save(customer);
    }
    public Customer get(String id) { return repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found")); }
    public List<Customer> search(String query) {
        if (query == null || query.isBlank()) return repository.findAll();
        return repository.findByStatusAndFirstNameContainingIgnoreCaseOrStatusAndLastNameContainingIgnoreCaseOrStatusAndEmailContainingIgnoreCase(
                CustomerStatus.ACTIVE, query, CustomerStatus.ACTIVE, query, CustomerStatus.ACTIVE, query);
    }
    public Customer update(String id, CustomerRequest request) { Customer c=get(id); ensureUnique(request, id); apply(c, request); return repository.save(c); }
    public Customer deactivate(String id) { Customer c=get(id); c.deactivate(); return repository.save(c); }
    private void ensureUnique(CustomerRequest r, String id) {
        repository.findAll().stream().filter(c -> !c.getId().equals(id)).forEach(c -> {
            if (c.getEmail().equalsIgnoreCase(r.email())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already belongs to a customer");
            if (r.taxIdentifier()!=null && r.taxIdentifier().equals(c.getTaxIdentifier())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Tax identifier already belongs to a customer");
        });
    }
    private void apply(Customer c, CustomerRequest r) { c.update(r.firstName().trim(), r.lastName().trim(), r.email(), r.phoneNumber(),
            r.dateOfBirth()==null ? null : r.dateOfBirth().toString(), r.taxIdentifier(), r.addressLine1(), r.addressLine2(), r.city(), r.state(), r.postalCode(), r.country()); }
}
