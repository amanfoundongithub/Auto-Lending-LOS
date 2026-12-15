package com.autolos.servicing.repository;

import com.autolos.servicing.domain.LoanAccount;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface LoanAccountRepository extends MongoRepository<LoanAccount, String> {
    List<LoanAccount> findByCustomerIdAndStatus(String customerId, String status);
    List<LoanAccount> findByCustomerId(String customerId);
}
