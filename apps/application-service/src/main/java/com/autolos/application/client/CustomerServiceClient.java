package com.autolos.application.client;

import com.autolos.application.domain.ApplicantDetails;
import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.dto.LinkRelationshipsRequest;
import com.autolos.contracts.enums.CustomerRelationshipType;
import com.autolos.contracts.new_deal.ApplicantRecord;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Component
@Slf4j
public class CustomerServiceClient {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private        final RestClient customerClient;

    public CustomerServiceClient(
        @Qualifier("customerClient") RestClient customerClient
    ) {
        this.customerClient = customerClient;
    }

    public String resolveCustomer(String applicationId, ApplicantRecord applicant) {

        BigDecimal monthlyIncome = applicant.employment() == null
            ? ZERO
            : zero(applicant.employment().statedGrossMonthlyIncome())
                .add(zero(applicant.employment().otherMonthlyIncome()))
                .max(ZERO);

        ApplicantDto request = new ApplicantDto(
            null,
            applicant.firstName().trim(),
            applicant.lastName().trim(),
            applicant.dateOfBirth(),
            applicant.taxIdentifier(),
            applicant.email().trim().toLowerCase(Locale.ROOT),
            applicant.mobileNumber().trim(),
            monthlyIncome,
            zero(applicant.monthlyHousingExpense()),
            applicant.employment() == null ? null : applicant.employment().employerName(),
            applicant.employment() == null ? null : applicant.employment().monthsOnJob(),
            applicationId
        );

        try {
            log.info("[CUSTOMER SERVICE CLIENT] Sending customer resolution request for applicationId={}", applicationId);

            CustomerResolutionResponse response = customerClient.post()
                .uri("/api/v1/customers/resolve")
                .body(request)
                .retrieve()
                .body(CustomerResolutionResponse.class);

            if (response == null || !hasText(response.id())) {
                throw new IllegalStateException("Customer Service returned no customer ID from resolve");
            }
            return response.id();
        } catch (ResponseStatusException ex) {
            log.error("[CUSTOMER SERVICE CLIENT] Error while getting response from customer service", ex);
            return null;
        }

    }

    public void linkCoApplicants(String applicationId, String primaryCustomerId, List<ApplicantDetails> coApplicants) {

        if (!hasText(applicationId) || !hasText(primaryCustomerId) || coApplicants == null) {
            return;
        }

        List<LinkRelationshipsRequest.LinkEntry> entries = coApplicants.stream()
            .filter(applicant -> applicant != null && hasText(applicant.getCustomerId()))
            .map(applicant -> new LinkRelationshipsRequest.LinkEntry(
                applicant.getCustomerId(), CustomerRelationshipType.CO_SIGNER))
            .toList();

        if (entries.isEmpty()) {
            return;
        }

        LinkRelationshipsRequest request = new LinkRelationshipsRequest(
            primaryCustomerId, applicationId, entries);
        try {
            log.info("[CUSTOMER SERVICE CLIENT] Sending customer's co-applicants linking request to customer service...");
            customerClient.post()
                .uri("/api/v1/customers/relationships/link")
                .body(request)
                .retrieve()
                .toBodilessEntity();
        } catch (ResponseStatusException ex) {
            log.error("[CUSTOMER SERVICE CLIENT] Error during resolution of customer links", ex);
        }

    }

    private static BigDecimal zero(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    public record CustomerResolutionResponse(String id) {}
}
