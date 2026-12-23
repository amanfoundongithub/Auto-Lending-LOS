package com.autolos.decision.underwriting.handlers;

import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.dto.QualifyingIncomeSummary;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.SubmissionApplicantDetails;
import com.autolos.decision.client.IncomeServiceClient;
import com.autolos.decision.underwriting.UnderwritingContext;
import com.autolos.decision.underwriting.UnderwritingHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

@Component
@Order(7)
@RequiredArgsConstructor
@Slf4j
public class CapacityRatioHandler implements UnderwritingHandler {

    private final IncomeServiceClient incomeServiceClient;

    @Override
    public void handle(UnderwritingContext context) {
        log.info("Starting capacity ratio");
        ApplicationSubmittedPayload app = context.getApp();
        List<ApplicantDto> coApplicants = context.getCoApplicants();
        BigDecimal primaryBureauDebt = context.getPrimaryBureauDebt();
        BigDecimal coBureauDebt = context.getCoBureauDebt();
        BigDecimal contractMonthlyPayment = context.getContractMonthlyPayment();

        BigDecimal statedHouseholdIncome = monthlyGrossIncome(app.primaryApplicant(), app.primaryApplicantDetails());
        BigDecimal householdHousingExpense = monthlyHousingExpense(app.primaryApplicant(), app.primaryApplicantDetails());
        List<SubmissionApplicantDetails> coApplicantDetails = app.coApplicantDetails() == null
            ? List.of() : app.coApplicantDetails();
        for (int i = 0; i < coApplicants.size(); i++) {
            ApplicantDto coApplicant = coApplicants.get(i);
            if (coApplicant == null) continue;
            SubmissionApplicantDetails details = i < coApplicantDetails.size() ? coApplicantDetails.get(i) : null;
            statedHouseholdIncome = statedHouseholdIncome.add(monthlyGrossIncome(coApplicant, details));
            householdHousingExpense = householdHousingExpense.add(monthlyHousingExpense(coApplicant, details));
        }

        Optional<QualifyingIncomeSummary> incomeSummaryOpt = incomeServiceClient.fetchQualifyingSummary(app.applicationId());

        BigDecimal grossHouseholdIncome = incomeSummaryOpt
            .map(QualifyingIncomeSummary::totalQualifyingMonthlyIncome)
            .filter(val -> val.compareTo(BigDecimal.ZERO) > 0)
            .orElse(statedHouseholdIncome);

        BigDecimal undisclosedMonthlyDebt = incomeSummaryOpt
            .map(QualifyingIncomeSummary::undisclosedMonthlyDebtDetected)
            .orElse(BigDecimal.ZERO);

        BigDecimal totalMonthlyDebt = householdHousingExpense
            .add(primaryBureauDebt)
            .add(coBureauDebt)
            .add(undisclosedMonthlyDebt)
            .add(contractMonthlyPayment);

        BigDecimal dti = totalMonthlyDebt
            .divide(grossHouseholdIncome, 4, RoundingMode.HALF_UP)
            .multiply(BigDecimal.valueOf(100))
            .setScale(2, RoundingMode.HALF_UP);

        BigDecimal pti = contractMonthlyPayment
            .divide(grossHouseholdIncome, 4, RoundingMode.HALF_UP)
            .multiply(BigDecimal.valueOf(100))
            .setScale(2, RoundingMode.HALF_UP);

        context.setIncomeSummary(incomeSummaryOpt);
        context.setDti(dti);
        context.setPti(pti);
    }

    private BigDecimal monthlyGrossIncome(ApplicantDto applicant, SubmissionApplicantDetails details) {
        if (details != null && details.employment() != null) {
            BigDecimal verified = details.employment().verifiedGrossMonthlyIncome();
            if (verified != null) return verified;
            return zeroIfNull(details.employment().statedGrossMonthlyIncome())
                .add(zeroIfNull(details.employment().otherMonthlyIncome()));
        }
        return applicant == null ? BigDecimal.ZERO : zeroIfNull(applicant.monthlyGrossIncome());
    }

    private BigDecimal monthlyHousingExpense(ApplicantDto applicant, SubmissionApplicantDetails details) {
        if (details != null && details.monthlyHousingPayment() != null) return details.monthlyHousingPayment();
        return applicant == null ? BigDecimal.ZERO : zeroIfNull(applicant.monthlyHousingExpense());
    }
    private BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
