package com.autolos.decision.client.impl;

import com.autolos.contracts.credit.CreditBureauPullRequest;
import com.autolos.contracts.credit.CreditBureauReportResponse;
import com.autolos.decision.client.CreditServiceClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Optional;

@Service
@Slf4j
public class CreditServiceClientImpl implements CreditServiceClient {

    private final RestClient creditClient;

    public CreditServiceClientImpl(
        @Qualifier("creditClient") RestClient creditClient
    ) {
        this.creditClient = creditClient;
    }

    @Override
    public Optional<CreditBureauReportResponse> getCreditReport(CreditBureauPullRequest request) {
        try {
            CreditBureauReportResponse creditResponse = creditClient.post()
                .uri("/api/v1/credit/bureau-pull")
                .body(request)
                .retrieve()
                .body(CreditBureauReportResponse.class);
            return Optional.ofNullable(creditResponse);
        } catch (Exception ex) {
            log.warn("[CREDIT SERVICE] Error while pulling credit reports", ex);
            return Optional.empty();
        }
    }

}
