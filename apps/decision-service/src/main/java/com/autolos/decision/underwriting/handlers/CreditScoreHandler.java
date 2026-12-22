package com.autolos.decision.underwriting.handlers;

import com.autolos.contracts.credit.CreditBureauPullRequest;
import com.autolos.contracts.credit.CreditBureauReportResponse;
import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.enums.CreditTier;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.CoApplicantCreditScore;
import com.autolos.decision.client.CreditServiceClient;
import com.autolos.decision.underwriting.UnderwritingContext;
import com.autolos.decision.underwriting.UnderwritingHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
@Order(3)
@RequiredArgsConstructor
@Slf4j
public class CreditScoreHandler implements UnderwritingHandler {

    private final CreditServiceClient creditServiceClient;

    @Override
    public void handle(UnderwritingContext context) {
        log.info("Starting credit service handler now.....");
        ApplicationSubmittedPayload app = context.getApp();

        CreditBureauPullRequest primaryCredReq = new CreditBureauPullRequest(
            app.primaryApplicant().taxId(),
            app.primaryApplicant().firstName(),
            app.primaryApplicant().lastName(),
            app.primaryApplicant().dateOfBirth().toString()
        );
        CreditBureauReportResponse primaryCredit = sanitizedCreditPull(primaryCredReq);

        int primaryScore = primaryCredit.creditScore();
        BigDecimal primaryBureauDebt = primaryCredit.totalMonthlyDebtObligations();
        boolean primaryBankruptcy = primaryCredit.hasBankruptcy();

        if (primaryBankruptcy) {
            context.getAdverseReasons().add("BANKRUPTCY_DISQUALIFICATION: Primary applicant has active/recent bankruptcy");
        }

        // 3. Co-Applicant Credit Pull & Score Blending
        BigDecimal coBureauDebt = BigDecimal.ZERO;
        List<CoApplicantCreditScore> coApplicantCreditScores = new ArrayList<>();
        List<Integer> availableCoScores = new ArrayList<>();
        for (ApplicantDto coApp : context.getCoApplicants()) {
            if (coApp == null || coApp.taxId() == null || coApp.taxId().isBlank()) continue;
            CreditBureauPullRequest coCredReq = new CreditBureauPullRequest(
                coApp.taxId(),
                coApp.firstName(),
                coApp.lastName(),
                coApp.dateOfBirth().toString()
            );

            CreditBureauReportResponse coCredit = sanitizedCreditPull(coCredReq);

            Integer score = coCredit.creditScore();
            BigDecimal debt = coCredit.totalMonthlyDebtObligations() == null
                ? BigDecimal.ZERO : coCredit.totalMonthlyDebtObligations();
            boolean bankruptcy = coCredit.hasBankruptcy();
            coBureauDebt = coBureauDebt.add(debt);
            availableCoScores.add(score);
            coApplicantCreditScores.add(new CoApplicantCreditScore(
                coApp.customerId(), coApp.firstName(), coApp.lastName(), score, debt, bankruptcy));
            if (bankruptcy) {
                context.getAdverseReasons().add("BANKRUPTCY_DISQUALIFICATION: Co-applicant " + coApp.firstName()
                    + " " + coApp.lastName() + " has active/recent bankruptcy");
            }
        }

        int effectiveScore = availableCoScores.isEmpty()
            ? primaryScore
            : (int) Math.round((primaryScore + availableCoScores.stream().mapToInt(Integer::intValue).sum())
            / (double) (availableCoScores.size() + 1));
        Integer coScore = availableCoScores.isEmpty() ? null : availableCoScores.get(0);
        CreditTier tier = determineCreditTier(effectiveScore);

        context.setPrimaryScore(primaryScore);
        context.setPrimaryBureauDebt(primaryBureauDebt != null ? primaryBureauDebt : BigDecimal.ZERO);
        context.setCoBureauDebt(coBureauDebt);
        context.getCoApplicantCreditScores().addAll(coApplicantCreditScores);
        context.setCoScore(coScore);
        context.setEffectiveScore(effectiveScore);
        context.setTier(tier);

    }

    private CreditBureauReportResponse sanitizedCreditPull(CreditBureauPullRequest req) {
        Optional<CreditBureauReportResponse> fetchedCreditResponse = creditServiceClient.getCreditReport(req);
        if(fetchedCreditResponse.isEmpty()) {
            log.warn("[EVALUATION ENGINE] Credit report could not be obtained.");
            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY, "Credit service is down"
            );
        }
        return fetchedCreditResponse.get();
    }

    private CreditTier determineCreditTier(int score) {
        if (score >= 740) return CreditTier.SUPER_PRIME;
        if (score >= 680) return CreditTier.PRIME;
        if (score >= 620) return CreditTier.NEAR_PRIME;
        return CreditTier.SUBPRIME;
    }

}
