package com.autolos.funding.repository;

import com.autolos.funding.domain.FundedLoanDocument;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FundedLoanRepository extends MongoRepository<FundedLoanDocument, String> {
    Optional<FundedLoanDocument> findByApplicationId(String applicationId);
}