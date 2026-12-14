package com.autolos.application.repository;

import com.autolos.application.domain.ApplicationDocument;
import com.autolos.contracts.enums.ApplicationStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.Optional;

public interface ApplicationRepository extends MongoRepository<ApplicationDocument, String> {
    Optional<ApplicationDocument> findByIdempotencyKey(String idempotencyKey);

    Optional<ApplicationDocument> findFirstByPrimaryApplicantTaxIdentifierAndVehicleDetailsVinAndDealerDetailsDealerIdAndStatusIn(
        String taxIdentifier, String vin, String dealerId, Collection<ApplicationStatus> statuses);
}
