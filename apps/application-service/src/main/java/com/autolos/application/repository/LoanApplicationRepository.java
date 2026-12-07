package com.autolos.application.repository;

import com.autolos.application.domain.LoanApplicationDocument;
import com.autolos.contracts.enums.ApplicationStatus;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface LoanApplicationRepository extends MongoRepository<LoanApplicationDocument, String> {
    List<LoanApplicationDocument> findByDealerId(String dealerId);
    List<LoanApplicationDocument> findByDealerIdAndStatus(String dealerId, ApplicationStatus status);
    List<LoanApplicationDocument> findByStatus(ApplicationStatus status);
}