package com.autolos.application.service;

import com.autolos.application.domain.ApplicantDetails;
import com.autolos.contracts.dto.LinkRelationshipsRequest;
import com.autolos.contracts.enums.CustomerRelationshipType;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class CustomerRelationshipClient {

    private final RestClient customerClient;

    public CustomerRelationshipClient(@Qualifier("customerClient") RestClient customerClient) {
        this.customerClient = customerClient;
    }

    public void linkCoApplicants(
        String applicationId,
        String primaryCustomerId,
        List<ApplicantDetails> coApplicants) {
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
        customerClient.post()
            .uri("/api/v1/customers/relationships/link")
            .body(request)
            .retrieve()
            .toBodilessEntity();
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
