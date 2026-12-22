package com.autolos.decision.underwriting;

import com.autolos.contracts.collateral.VehicleValuationResponse;
import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.dto.ComplianceCheckResult;
import com.autolos.contracts.dto.CustomerExposureResponse;
import com.autolos.contracts.dto.DealStructureDto;
import com.autolos.contracts.dto.DealerReserveDetails;
import com.autolos.contracts.dto.QualifyingIncomeSummary;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.enums.CreditTier;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.CoApplicantCreditScore;
import com.autolos.contracts.events.DecisionRenderedPayload;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Getter
@Setter
public class UnderwritingContext {

    // 1. Immutable Inputs
    private final ApplicationSubmittedPayload app;
    private final List<ApplicantDto> coApplicants;
    private final DealStructureDto dealStructure;
    private final CustomerExposureResponse customerExposure;

    // 2. Accumulating Outputs
    private final List<String> adverseReasons = new ArrayList<>();
    private final List<String> stips = new ArrayList<>();
    private final List<String> manualReviewReasons = new ArrayList<>();
    private DecisionRenderedPayload terminalDecision;

    // 3. Stage 0: Compliance
    private ComplianceCheckResult compliance;

    // 4. Stage 1: Collateral
    private VehicleValuationResponse valuation;
    private boolean collateralEligible = true;

    // 5. Stages 2 & 3: Credit Pull & Blending
    private int primaryScore;
    private Integer coScore;
    private int effectiveScore;
    private CreditTier tier;
    private BigDecimal primaryBureauDebt = BigDecimal.ZERO;
    private BigDecimal coBureauDebt = BigDecimal.ZERO;
    private final List<CoApplicantCreditScore> coApplicantCreditScores = new ArrayList<>();

    // 6. Stages 4 & 5: Trade-In, Deal Sizing & LTV
    private BigDecimal negativeEquity = BigDecimal.ZERO;
    private BigDecimal totalFinanced = BigDecimal.ZERO;
    private BigDecimal collateralBase = BigDecimal.ZERO;
    private BigDecimal ltv = BigDecimal.ZERO;

    // 7. Stage 6: Pricing & Dealer Reserve
    private DealerReserveDetails dealerReserve;
    private BigDecimal buyRate = BigDecimal.ZERO;
    private BigDecimal contractApr = BigDecimal.ZERO;
    private BigDecimal contractMonthlyPayment = BigDecimal.ZERO;

    // 8. Stage 7: Capacity Ratios
    private Optional<QualifyingIncomeSummary> incomeSummary = Optional.empty();
    private BigDecimal dti = BigDecimal.ZERO;
    private BigDecimal pti = BigDecimal.ZERO;

    // 9. Stage 8: Policy Evaluation Flags
    private BigDecimal maxLtvPolicy = BigDecimal.ZERO;
    private boolean hardLtvExceeded;
    private boolean hardDtiExceeded;
    private boolean creditScoreTooLow;
    private boolean eligibleForCounterOffer;

    private UnderwritingContext(
        ApplicationSubmittedPayload app,
        List<ApplicantDto> coApplicants,
        DealStructureDto dealStructure,
        CustomerExposureResponse customerExposure
    ) {
        this.app = app;
        this.coApplicants = coApplicants;
        this.dealStructure = dealStructure;
        this.customerExposure = customerExposure;
    }

    public static UnderwritingContext initialize(
        ApplicationSubmittedPayload app,
        DealStructureDto dealStructure,
        CustomerExposureResponse customerExposure
    ) {
        List<ApplicantDto> coApplicants = app.coApplicants() == null
            ? new ArrayList<>()
            : new ArrayList<>(app.coApplicants());
        if (coApplicants.isEmpty() && app.coApplicant() != null) {
            coApplicants.add(app.coApplicant());
        }
        return new UnderwritingContext(app, coApplicants, dealStructure, customerExposure);
    }

    public BigDecimal householdExposure() {
        return customerExposure == null || customerExposure.totalHouseholdExposure() == null
            ? BigDecimal.ZERO
            : customerExposure.totalHouseholdExposure();
    }

    public String kycStatus() {
        return customerExposure == null || customerExposure.kycOverallStatus() == null
            ? "PENDING"
            : customerExposure.kycOverallStatus();
    }

    public DecisionRenderedPayload toComplianceDecline(ComplianceCheckResult compliance, List<String> reasons) {
        return new DecisionRenderedPayload(
            app.applicationId(),
            ApplicationStatus.DECIDED_DECLINED,
            CreditTier.SUBPRIME,
            580,
            580,
            null,
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            List.of(),
            List.copyOf(reasons),
            null,
            null,
            compliance,
            Instant.now(),
            app.selectedDealScenarioId(),
            List.of(),
            householdExposure(),
            kycStatus()
        );
    }
}
