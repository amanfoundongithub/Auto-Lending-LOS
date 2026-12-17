package com.autolos.fraud.repository;

import com.autolos.contracts.enums.FraudDisposition;
import com.autolos.fraud.domain.FraudCaseDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface FraudCaseRepository extends MongoRepository<FraudCaseDocument, String> {
    Optional<FraudCaseDocument> findByApplicationId(String applicationId);
    List<FraudCaseDocument> findAllByStatusOrderByCreatedAtDesc(FraudDisposition status);
}
