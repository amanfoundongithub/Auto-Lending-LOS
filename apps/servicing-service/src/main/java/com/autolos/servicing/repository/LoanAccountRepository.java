package com.autolos.servicing.repository;

import com.autolos.servicing.domain.LoanAccount;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface LoanAccountRepository extends MongoRepository<LoanAccount, String> {}
