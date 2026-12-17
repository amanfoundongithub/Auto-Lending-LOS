package com.autolos.fraud.repository;

import com.autolos.fraud.domain.FraudAssessmentDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface FraudAssessmentRepository extends MongoRepository<FraudAssessmentDocument, String> {
    Optional<FraudAssessmentDocument> findByApplicationId(String applicationId);
}
