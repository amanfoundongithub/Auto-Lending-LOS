package com.autolos.application.service.impl;

import com.autolos.application.calculator.DeskingCalculator;
import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.domain.DealerOptionDetails;
import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.models.NewApplicationRequest;
import com.autolos.application.repository.ApplicationRepository;
import com.autolos.application.service.ApplicationDraftService;
import com.autolos.contracts.new_deal.ApplicantRecord;
import com.autolos.contracts.new_deal.DealRecord;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class ApplicationDraftServiceImpl implements ApplicationDraftService {

    private final ApplicationRepository repository;
    private final DeskingCalculator     deskingCalculator;

    @Override
    public ApplicationResponse init(NewApplicationRequest request, String idempotencyKey) {
//
//        if(idempotencyKey == null || idempotencyKey.isBlank()) {
//            log.warn("[APPLICATION_INIT] No idempotencyKey has been found in the request. Aborting the request.");
//            return null;
//        }
//
//        Optional<ApplicationDocument> documentSearchByIdempotencyKey = repository.findByIdempotencyKey(idempotencyKey);
//        if(documentSearchByIdempotencyKey.isPresent()) {
//            log.warn("[APPLICATION_INIT] idempotencyKey duplication detected. Returning the found document");
//            return null;
//        }

        String applicationId = generateUniqueApplicationId();
        log.info("[APPLICATION_INIT] Starting request to generate a new application. Generated applicationId={} idempotencyKey={}",
            applicationId, idempotencyKey);

        ApplicationDocument newApplication =
            new ApplicationDocument(applicationId, "");

        // 1. Add primary applicant details if present
        if(request.primaryApplicant() != null) {
            newApplication.addPrimaryApplicant(request.primaryApplicant());
        }

        // 2. Add co-applicant details if present
        if(request.coApplicants() != null) {
            for(ApplicantRecord applicantRecord : request.coApplicants()) {
                newApplication.addCoApplicant(applicantRecord);
            }
        }

        // 3. Add dealer records if present
        if(request.dealer() != null) {
            newApplication.addDealerDetails(request.dealer());
        }

        // 4. Add vehicle records if present
        if(request.vehicle() != null) {
            newApplication.addVehicleDetails(request.vehicle());
        }

        // 5. Add deal structure records if present
        if(request.dealStructure() != null) {
            for(DealRecord dealRecord : request.dealStructure()) {
                DealerOptionDetails rawDetails = newApplication.createDealerOptions(dealRecord, false);
                rawDetails = deskingCalculator.calculate(rawDetails, newApplication);
                newApplication.addDealerOptions(rawDetails);
            }
        }

        // 6. Finally add the consent details
        if(request.consentRecord() != null) {
            newApplication.addConsentDetails(request.consentRecord());
        }

        // Save the application
        repository.save(newApplication);

        return null;
    }

    private String generateUniqueApplicationId() {
        return "APPLICATION-" + UUID.randomUUID().toString().toUpperCase().substring(0, 8);
    }
}
