package com.autolos.customer.controller;

import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.dto.CustomerExposureResponse;
import com.autolos.contracts.dto.LinkRelationshipsRequest;
import com.autolos.customer.domain.Customer;
import com.autolos.customer.model.CustomerRequest;
import com.autolos.customer.model.MergeCustomersRequest;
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

    @PostMapping("/resolve")
    public ResponseEntity<Customer> resolve(
        @Valid @RequestBody ApplicantDto request
    ) {
        Customer resolvedCustomer = service.resolveOrGet(request);
        return ResponseEntity.ok(resolvedCustomer);
    }

    @PostMapping("/relationships/link")
    public ResponseEntity<Void> linkRelationships(
        @Valid @RequestBody LinkRelationshipsRequest request
    ) {
        service.linkHouseholdRelationships(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/merge")
    public ResponseEntity<Customer> merge(@Valid @RequestBody MergeCustomersRequest request) {
        return ResponseEntity.ok(service.mergeCustomers(request));
    }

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

    @GetMapping("/{id}/exposure")
    public CustomerExposureResponse getExposure(@PathVariable String id) {
        return service.getExposure(id);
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
