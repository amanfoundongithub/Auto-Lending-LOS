package com.autolos.application.service;

import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.new_deal.ApplicantRecord;
import java.math.BigDecimal;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class CustomerResolveClient {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final RestClient customerClient;

    public CustomerResolveClient(@Qualifier("customerClient") RestClient customerClient) {
        this.customerClient = customerClient;
    }

    /**
     * Draft applicants can be incomplete. Resolve once the fields required by the current
     * Customer Service resolve contract are present.
     */
    public String resolveCustomerId(String applicationId, ApplicantRecord applicant) {
        if (!hasText(applicant.firstName())
            || !hasText(applicant.lastName())
            || applicant.dateOfBirth() == null
            || !hasText(applicant.taxIdentifier())
            || !hasText(applicant.email())
            || !hasText(applicant.mobileNumber())) {
            return null;
        }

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

        CustomerResolutionResponse response = customerClient.post()
            .uri("/api/v1/customers/resolve")
            .body(request)
            .retrieve()
            .body(CustomerResolutionResponse.class);

        if (response == null || !hasText(response.id())) {
            throw new IllegalStateException("Customer Service returned no customer ID from resolve");
        }
        return response.id();
    }

    private static BigDecimal zero(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    public record CustomerResolutionResponse(String id) {}
}
