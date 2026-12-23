package com.autolos.decision.client;

import com.autolos.contracts.credit.CreditBureauPullRequest;
import com.autolos.contracts.credit.CreditBureauReportResponse;

import java.util.Optional;

public interface CreditServiceClient {
    Optional<CreditBureauReportResponse> getCreditReport(CreditBureauPullRequest request);
}
