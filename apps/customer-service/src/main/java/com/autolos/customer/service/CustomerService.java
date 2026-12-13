package com.autolos.customer.service;


import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.customer.domain.Customer;
import com.autolos.customer.model.CustomerRequest;

import java.util.List;

public interface CustomerService {
    Customer       resolveOrGet(ApplicantDto applicantDetails);
    Customer       create(CustomerRequest request);
    Customer       getById(String id);
    List<Customer> searchByQuery(String query);
    Customer       update(String id, CustomerRequest request);
    void           deactivate(String id);
}
