package com.autolos.income.repository;

import com.autolos.income.domain.IncomeAssessmentDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface IncomeAssessmentRepository extends MongoRepository<IncomeAssessmentDocument, String> {
    Optional<IncomeAssessmentDocument> findByApplicationId(String applicationId);
}
