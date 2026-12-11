package com.autolos.credit.service;

import com.autolos.contracts.credit.CreditBureauPullRequest;
import com.autolos.contracts.credit.CreditBureauReportResponse;

public interface CreditIntegrationService {
    CreditBureauReportResponse pullReport(CreditBureauPullRequest request);
}
