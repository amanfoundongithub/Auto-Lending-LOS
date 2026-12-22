package com.autolos.application.service.impl;

import com.autolos.application.calculator.DeskingCalculator;
import com.autolos.application.client.CustomerServiceClient;
import com.autolos.application.client.DealerServiceClient;
import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.domain.DealerOptionDetails;
import com.autolos.application.mapper.ApplicationMapper;
import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.models.NewApplicationRequest;
import com.autolos.application.models.UpdateApplicationRequest;
import com.autolos.application.repository.ApplicationRepository;
import com.autolos.application.service.ApplicationDraftService;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.new_deal.ApplicantRecord;
import com.autolos.contracts.new_deal.DealRecord;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class ApplicationDraftServiceImpl implements ApplicationDraftService {

    private final ApplicationRepository repository;
    private final ApplicationMapper mapper;
    private final DeskingCalculator     deskingCalculator;
    private final DealerServiceClient   dealerServiceClient;
    private final CustomerServiceClient customerServiceClient;

    @Override
    public ApplicationResponse init(NewApplicationRequest request, String idempotencyKey) {

        log.info("[APPLICATION DRAFT] Received request to create new draft application for borrower={} {}, idempotencyKey={}.",
            request.primaryApplicant().firstName(),
            request.primaryApplicant().lastName(),
            idempotencyKey);

        if(idempotencyKey == null || idempotencyKey.isBlank()) {
            log.warn("[APPLICATION DRAFT] No idempotencyKey has been found in the request. Please send an idempotencyKey to create application.");
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "No idempotencyKey is there, please send one in the header."
            );
        }

        Optional<ApplicationDocument> documentSearchByIdempotencyKey = repository.findByIdempotencyKey(idempotencyKey);
        if(documentSearchByIdempotencyKey.isPresent()) {
            ApplicationDocument existing = documentSearchByIdempotencyKey.get();
            linkHouseholdRelationships(existing);
            log.warn("[APPLICATION DRAFT] Found existing application with the idempotencyKey={} (applicationId={}). Returning the found application...",
                idempotencyKey,
                existing.getId());
            return mapper.toResponse(existing);
        }

        // Generate new application id
        String applicationId = generateUniqueApplicationId();
        log.info("[APPLICATION DRAFT] Starting request to generate a new application. Generated applicationId={} idempotencyKey={}",
            applicationId, idempotencyKey);

        ApplicationDocument newApplication =
            new ApplicationDocument(applicationId, idempotencyKey);

        // 1. Add primary applicant details if present
        if(request.primaryApplicant() != null) {
            String customerId = customerServiceClient.resolveCustomer(applicationId, request.primaryApplicant());
            newApplication.addPrimaryApplicant(request.primaryApplicant(), customerId);
        }

        // 2. Add co-applicant details if present
        if(request.coApplicants() != null) {
            for(ApplicantRecord applicantRecord : request.coApplicants()) {
                String customerId = customerServiceClient.resolveCustomer(applicationId, applicantRecord);
                newApplication.addCoApplicant(applicantRecord, customerId);
            }
        }

        // 3. Add dealer records if present
        if(request.dealer() != null) {
            newApplication.addDealerDetails(request.dealer());
            refreshDealerProfile(newApplication, request.dealer().dealerId(), request.dealer().branchCode());
        }

        // 4. Add vehicle records if present
        if(request.vehicle() != null) {
            newApplication.addVehicleDetails(request.vehicle());
        }

        // 5. Add deal structure records if present
        if(request.dealStructure() != null) {
            for(DealRecord dealRecord : request.dealStructure()) {
                DealerOptionDetails rawDetails = newApplication.createDealerOptions(dealRecord, dealRecord.selected());
                rawDetails = deskingCalculator.calculate(rawDetails, newApplication);
                newApplication.addDealerOptions(rawDetails);
            }
        }

        // 6. Finally add the consent details
        if(request.consentRecord() != null) {
            newApplication.addConsentDetails(request.consentRecord());
        }

        // Save the application
        ApplicationDocument saved = repository.save(newApplication);
        linkHouseholdRelationships(saved);
        log.info("[APPLICATION DRAFT] Saved new application draft for applicationId={}", applicationId);

        return mapper.toResponse(saved);
    }

    @Override
    public ApplicationResponse patch(UpdateApplicationRequest request, String applicationId) {

        log.info("[APPLICATION DRAFT] Received request to update the draft with applicationId={}",
            applicationId);
        if (request == null) {
            log.warn("[APPLICATION DRAFT] No field found to update the application. Aborting...");
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Update body is required to update at least one field."
            );
        }

        Optional<ApplicationDocument> queryApplication = repository.findById(applicationId);
        if(queryApplication.isEmpty()) {
            log.warn("[APPLICATION DRAFT] No application found with the given applicationId={}", applicationId);
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "No application found for the id=" + applicationId
            );
        }
        ApplicationDocument application = queryApplication.get();

        if (application.getStatus() != ApplicationStatus.DRAFT) {
            log.warn("[APPLICATION DRAFT] Cannot update the current application(applicationId={}) as it is not in DRAFT stage.",
                applicationId);
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Only draft applications can be updated. Current applicationId=" + applicationId + " status is: " + application.getStatus().toString());
        }

        if (request.primaryApplicant() != null) {
            String customerId = customerServiceClient.resolveCustomer(applicationId, request.primaryApplicant());
            application.updatePrimaryApplicant(request.primaryApplicant(), customerId);
        }
        if (request.coApplicants() != null) {
            List<String> customerIds = request.coApplicants().stream()
                .map(applicant -> customerServiceClient.resolveCustomer(applicationId, applicant))
                .toList();
            application.replaceCoApplicants(request.coApplicants(), customerIds);
        }
        if (request.dealer() != null) {
            application.updateDealerDetails(request.dealer());
            refreshDealerProfile(application, request.dealer().dealerId(), request.dealer().branchCode());
        }
        if (request.vehicle() != null) {
            application.updateVehicleDetails(request.vehicle());
        }
        if (request.dealStructure() != null) {
            List<DealerOptionDetails> options = new ArrayList<>();
            for (DealRecord dealRecord : request.dealStructure()) {
                DealerOptionDetails option = application.createDealerOptions(dealRecord, dealRecord.selected());
                options.add(deskingCalculator.calculate(option, application));
            }
            application.replaceDealerOptions(options);
        }
        if (request.consentRecord() != null) {
            application.updateConsentDetails(request.consentRecord());
        }

        application.setUpdatedAt(Instant.now());
        ApplicationDocument saved = repository.save(application);
        linkHouseholdRelationships(saved);
        log.info("[APPLICATION DRAFT] Updated draft applicationId={} successfully", applicationId);
        return mapper.toResponse(saved);
    }

    private void linkHouseholdRelationships(ApplicationDocument application) {
        if (application.getPrimaryApplicant() == null) {
            return;
        }
        customerServiceClient.linkCoApplicants(
            application.getId(),
            application.getPrimaryApplicant().getCustomerId(),
            application.getCoApplicants());
    }

    private void refreshDealerProfile(ApplicationDocument application, String dealerId, String rooftopId) {
        var profile = dealerServiceClient.getProfile(dealerId, rooftopId);
        if (profile == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Dealer service returned an empty origination profile");
        }

        var dealerDetails = application.getDealerDetails();
        dealerDetails.setDealerTierAtSubmission(profile.dealerTier() == null ? null : profile.dealerTier().name());
        dealerDetails.setMaxMarkupBpsAtSubmission((float) profile.maxMarkupBpsStandard());
        dealerDetails.setReserveSplitPercentAtSubmission(profile.reserveSplitPercent() == null
            ? 0f : profile.reserveSplitPercent().floatValue());
    }

    private String generateUniqueApplicationId() {
        return "APPLICATION-" + UUID.randomUUID().toString().toUpperCase().substring(0, 8);
    }
}
