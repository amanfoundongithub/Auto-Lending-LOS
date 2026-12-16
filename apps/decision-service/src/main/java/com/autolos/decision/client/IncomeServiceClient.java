package com.autolos.decision.client;

import com.autolos.contracts.dto.QualifyingIncomeSummary;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Optional;

@Service
@Slf4j
public class IncomeServiceClient {

    private final RestClient restClient;

    public IncomeServiceClient(
        RestClient.Builder restClientBuilder,
        @Value("${services.income.url}") String incomeServiceBaseUrl) {
        this.restClient = restClientBuilder
            .baseUrl(incomeServiceBaseUrl)
            .build();
    }

    public Optional<QualifyingIncomeSummary> fetchQualifyingSummary(String applicationId) {
        try {
            QualifyingIncomeSummary summary = restClient.get()
                .uri("/api/v1/income/applications/{applicationId}/summary", applicationId)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, (req, res) -> {
                    log.debug("No income assessment yet for applicationId={} (HTTP {})",
                        applicationId, res.getStatusCode());
                })
                .body(QualifyingIncomeSummary.class);

            return Optional.ofNullable(summary);
        } catch (Exception ex) {
            log.warn("Unable to reach income-service for applicationId={}, falling back to stated income: {}",
                applicationId, ex.getMessage());
            return Optional.empty();
        }
    }

}
