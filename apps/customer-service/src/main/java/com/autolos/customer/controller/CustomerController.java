package com.autolos.customer.controller;

import com.autolos.customer.domain.Customer;
import com.autolos.customer.model.CustomerRequest;
import com.autolos.customer.service.CustomerService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService service;

    @PostMapping
    public ResponseEntity<Customer> create(@Valid @RequestBody CustomerRequest request) {
        Customer customer=service.create(request);
        return ResponseEntity.created(URI.create("/api/v1/customers/"+customer.getId())).body(customer);
    }

    @GetMapping
    public List<Customer> search(@RequestParam(required=false) String q) {
        return service.searchByQuery(q);
    }

    @GetMapping("/{id}")
    public Customer get(@PathVariable String id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    public Customer update(@PathVariable String id, @Valid @RequestBody CustomerRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivate(@PathVariable String id) {
        service.deactivate(id); return ResponseEntity.noContent().build();
    }

}
