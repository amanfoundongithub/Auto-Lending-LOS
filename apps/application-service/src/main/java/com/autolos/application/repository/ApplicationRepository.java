package com.autolos.application.repository;

import com.autolos.application.domain.ApplicationDocument;
import com.autolos.contracts.enums.ApplicationStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.Optional;
import java.util.List;

public interface ApplicationRepository extends MongoRepository<ApplicationDocument, String> {
    Optional<ApplicationDocument> findByIdempotencyKey(String idempotencyKey);

    List<ApplicationDocument> findByDealerDetailsDealerId(String dealerId);
    List<ApplicationDocument> findByDealerDetailsDealerIdAndStatus(String dealerId, ApplicationStatus status);
    List<ApplicationDocument> findByStatus(ApplicationStatus status);
    List<ApplicationDocument> findByPrimaryApplicantCustomerIdOrCoApplicantsCustomerId(
        String primaryCustomerId, String coApplicantCustomerId);

    Optional<ApplicationDocument> findFirstByPrimaryApplicantTaxIdentifierAndVehicleDetailsVinAndDealerDetailsDealerIdAndStatusNotIn(
        String taxIdentifier, String vin, String dealerId, Collection<ApplicationStatus> statuses);
}
