package com.autolos.customer.mapper;

import com.autolos.customer.domain.Customer;
import com.autolos.customer.model.CustomerRequest;

public interface CustomerMapper {
    Customer toCustomer(CustomerRequest request);
    Customer update(Customer existing, CustomerRequest updateRequest);
}
