package com.autolos.application.domain;

import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.dto.CounterOfferDetails;
import com.autolos.contracts.dto.DealStructureDto;
import com.autolos.contracts.dto.IncomeVerificationResult;
import com.autolos.contracts.dto.PolicyOverrideRecord;
import com.autolos.contracts.dto.VehicleDto;
import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.dto.TradeInDetailsDto;
import com.autolos.contracts.dto.TilaFeeDto;
import com.autolos.contracts.enums.VehicleCondition;
import com.autolos.contracts.events.IncomeVerifiedPayload;
import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.contracts.new_deal.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Document(collection = "applications")
@AllArgsConstructor
public class ApplicationDocument {

    @Id
    private String id;

    private String idempotencyKey;
    private String submissionIdempotencyKey;

    @Version
    private Long version;

    @Indexed
    private ApplicationStatus status;

    // Applicants for the loan
    private ApplicantDetails primaryApplicant;
    private List<ApplicantDetails> coApplicants = new ArrayList<>();

    // Dealer details
    private DealerDetails dealerDetails;

    // Vehicle details
    private VehicleDetails vehicleDetails;

    // Dealer options provided by dealer
    private List<DealerOptionDetails> dealerOptions = new ArrayList<>();
    private String selectedDealScenarioId;

    // Consent records for reference
    private ConsentAuditDetails consentDetails;

    private String submittedByUserId;
    private boolean submissionEventDispatched;

    // Loan & lifecycle processing
    private List<StipulationItem> stipulations = new ArrayList<>();
    private UnderwritingSnapshot underwritingSnapshot;
    private List<SignatureRecord> signatures = new ArrayList<>();

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    private Instant submittedAt;

    // Lifecycle processing data shared by decision, contract, and funding flows.
    private String contractId;
    private String contractDocumentId;
    private String loanId;
    private Instant fundedAt;
    private String adverseActionNoticeId;
    private Instant adverseActionGeneratedAt;
    private Instant rateLockExpiresAt;
    private List<PolicyOverrideRecord> underwriterOverrides = new ArrayList<>();
    private IncomeVerificationResult incomeVerificationResult;
    private SignatureRecord primarySignatureRecord;
    private SignatureRecord coApplicantSignatureRecord;
    private SignatureRecord dealerSignatureRecord;
    private com.autolos.contracts.dto.DealStructureDto dealStructure;
    private com.autolos.contracts.dto.VehicleDto vehicle;

    private boolean fraudHoldActive;
    private String fraudCaseId;
    private Integer fraudScore;
    private String fraudStatus;
    private ApplicationStatus statusBeforeFraudHold;
    private DecisionRenderedPayload pendingFraudDecision;
    private String pendingFraudContractId;
    private String pendingFraudContractDocumentId;
    private Instant fraudDeclinedAt;

    @Indexed
    private Instant expiresAt;

    public ApplicationDocument(String applicationId, String idempotencyKey) {
        this.id = applicationId;
        this.idempotencyKey = idempotencyKey;
        this.status = ApplicationStatus.DRAFT;
        this.expiresAt = Instant.now().plus(14, ChronoUnit.DAYS);
    }

    public String getDealerId() {
        return dealerDetails == null ? null : dealerDetails.getDealerId();
    }

    public String getCustomerId() {
        return primaryApplicant == null ? null : primaryApplicant.getCustomerId();
    }

    public UnderwritingSnapshot getSnapshot() { return underwritingSnapshot; }
    public void setSnapshot(UnderwritingSnapshot snapshot) { this.underwritingSnapshot = snapshot; }
    public Instant getApplicationExpiresAt() { return expiresAt; }
    public void setApplicationExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public CounterOfferDetails getActiveCounterOffer() {
        return underwritingSnapshot == null ? null : underwritingSnapshot.counterOffer();
    }
    public void setActiveCounterOffer(CounterOfferDetails counterOffer) {
        if (underwritingSnapshot == null) return;
        UnderwritingSnapshot snapshot = underwritingSnapshot;
        underwritingSnapshot = new UnderwritingSnapshot(snapshot.decisionStatus(), snapshot.creditTier(),
            snapshot.creditScore(), snapshot.primaryCreditScore(), snapshot.coApplicantCreditScore(),
            snapshot.approvedAmount(), snapshot.buyRate(), snapshot.contractApr(), snapshot.ltvRatio(),
            snapshot.dtiRatio(), snapshot.ptiRatio(), snapshot.requiredStipulations(), snapshot.adverseActionReasons(),
            counterOffer, snapshot.dealerReserve(), snapshot.complianceCheckResult(), snapshot.decidedAt(),
            snapshot.evaluatedScenarioId(), snapshot.coApplicantCreditScores(), snapshot.coApplicantCreditScoreDetails(),
            snapshot.decisionSource(), snapshot.decidedByUserId(), snapshot.approvedTermMonths(),
            snapshot.approvedMonthlyPayment(), snapshot.householdExposureAtDecision(), snapshot.kycVerificationStatus(),
            snapshot.policyOverrides());
    }
    public com.autolos.contracts.dto.DealStructureDto getDealStructure() {
        if (dealStructure != null) return dealStructure;
        DealerOptionDetails option = selectedOption();
        if (option == null) return null;
        TradeInDetails trade = option.getTradeInDetails();
        BigDecimal gap = BigDecimal.ZERO, warranty = BigDecimal.ZERO;
        if (option.getAncillaryProductRecords() != null) for (AncillaryProductDetails product : option.getAncillaryProductRecords()) {
            BigDecimal price = product.getPrice() == null ? BigDecimal.ZERO : product.getPrice();
            if ("GAP".equalsIgnoreCase(product.getCode())) gap = gap.add(price); else warranty = warranty.add(price);
        }
        BigDecimal negativeEquity = trade == null ? BigDecimal.ZERO
            : zero(trade.getPayoffAmount()).subtract(zero(trade.getAllowanceAmount())).max(BigDecimal.ZERO);
        BigDecimal financed = zero(option.getNetAmountFinanced()).subtract(gap).subtract(warranty).subtract(negativeEquity);
        TradeInDetailsDto tradeDto = trade == null ? null : new TradeInDetailsDto(trade.getVehicleIdentifier(),
            trade.getManufacturer(), trade.getModel(), trade.getYear(), trade.getOdometerMileage() == null ? 0 : trade.getOdometerMileage().intValue(),
            trade.getAllowanceAmount(), trade.getPayoffAmount(), trade.getLienholderName(), null);
        List<TilaFeeDto> fees = List.of(new TilaFeeDto("Documentation fee", option.getDocumentationFee(), "DEALER", true),
            new TilaFeeDto("Registration and tax fee", option.getRegistrationAndTaxFee(), "GOVERNMENT", true));
        return new DealStructureDto(financed, option.getCashDownPayment(), trade == null ? null : trade.getAllowanceAmount(),
            trade == null ? null : trade.getPayoffAmount(), tradeDto, option.getRequestedTermMonths(), gap, warranty,
            BigDecimal.valueOf(option.getDealerMarkupBps()).movePointLeft(2), fees);
    }

    public com.autolos.contracts.dto.VehicleDto getVehicle() {
        if (vehicle != null) return vehicle;
        if (vehicleDetails == null) return null;
        VehicleCondition condition;
        try { condition = VehicleCondition.valueOf(vehicleDetails.getCondition().toUpperCase()); }
        catch (RuntimeException ex) { condition = VehicleCondition.USED; }
        DealerOptionDetails option = selectedOption();
        BigDecimal price = option != null && option.getVehicleSellingPrice() != null ? option.getVehicleSellingPrice() : vehicleDetails.getMsrp();
        return new VehicleDto(vehicleDetails.getVin(), vehicleDetails.getManufacturer(), vehicleDetails.getModel(),
            vehicleDetails.getYear(), vehicleDetails.getTrim(), vehicleDetails.getOdometerMileage() == null ? 0 : vehicleDetails.getOdometerMileage().intValue(), condition, price);
    }

    public ApplicantDto getCoApplicant() { return coApplicants == null || coApplicants.isEmpty() ? null : applicantDto(coApplicants.get(0)); }
    private DealerOptionDetails selectedOption() {
        return dealerOptions == null ? null : dealerOptions.stream().filter(DealerOptionDetails::isSelected).findFirst().orElse(null);
    }
    private static BigDecimal zero(BigDecimal value) { return value == null ? BigDecimal.ZERO : value; }
    private static ApplicantDto applicantDto(ApplicantDetails applicant) {
        ApplicantDetails.Employment employment = applicant.getEmployment();
        BigDecimal income = employment == null ? BigDecimal.ZERO : zero(employment.getStatedGrossMonthlyIncome()).add(zero(employment.getOtherMonthlyIncome()));
        return new ApplicantDto(applicant.getCustomerId(), applicant.getFirstName(), applicant.getLastName(), applicant.getDateOfBirth(),
            applicant.getTaxIdentifier(), applicant.getEmail(), applicant.getMobileNumber(), income,
            zero(applicant.getMonthlyHousingPayment()), employment == null ? null : employment.getEmployerName(),
            employment == null ? null : employment.getMonthsOnJob());
    }
    public boolean hasCoApplicant() { return coApplicants != null && !coApplicants.isEmpty(); }
    public boolean isFullySigned() {
        if (primarySignatureRecord == null) return false;
        if (!hasCoApplicant()) return true;
        for (int i = 1; i <= coApplicants.size(); i++) {
            final String role = "CO_APPLICANT_" + i;
            boolean signed = signatures != null && signatures.stream().anyMatch(sig -> role.equals(sig.role()));
            if (!signed && i == 1) signed = coApplicantSignatureRecord != null;
            if (!signed) return false;
        }
        return true;
    }
    public boolean areAllStipulationsCleared() {
        return stipulations == null || stipulations.isEmpty() || stipulations.stream().allMatch(
            item -> item.getStatus() == StipulationStatus.VERIFIED || item.getStatus() == StipulationStatus.WAIVED);
    }

    public void addPrimaryApplicant(ApplicantRecord applicantRecord) {
        addPrimaryApplicant(applicantRecord, null);
    }

    public void addPrimaryApplicant(ApplicantRecord applicantRecord, String customerId) {
        this.primaryApplicant = getApplicantFromRequest(applicantRecord, customerId);
    }

    public void updatePrimaryApplicant(ApplicantRecord applicantRecord) {
        updatePrimaryApplicant(applicantRecord, null);
    }

    public void updatePrimaryApplicant(ApplicantRecord applicantRecord, String customerId) {
        addPrimaryApplicant(applicantRecord, customerId);
    }

    public void addCoApplicant(ApplicantRecord applicantRecord) {
        addCoApplicant(applicantRecord, null);
    }

    public void addCoApplicant(ApplicantRecord applicantRecord, String customerId) {
        this.coApplicants.add(getApplicantFromRequest(applicantRecord, customerId));
    }

    public void replaceCoApplicants(List<ApplicantRecord> applicantRecords) {
        replaceCoApplicants(applicantRecords, null);
    }

    public void replaceCoApplicants(List<ApplicantRecord> applicantRecords, List<String> customerIds) {
        this.coApplicants = new ArrayList<>();
        if (applicantRecords != null) {
            for (int i = 0; i < applicantRecords.size(); i++) {
                String customerId = customerIds != null && i < customerIds.size() ? customerIds.get(i) : null;
                addCoApplicant(applicantRecords.get(i), customerId);
            }
        }
    }

    public boolean replaceCustomerReference(String oldCustomerId, String survivingCustomerId) {
        boolean changed = false;
        if (primaryApplicant != null && oldCustomerId.equals(primaryApplicant.getCustomerId())) {
            primaryApplicant.setCustomerId(survivingCustomerId);
            changed = true;
        }
        if (coApplicants != null) {
            for (ApplicantDetails coApplicant : coApplicants) {
                if (coApplicant != null && oldCustomerId.equals(coApplicant.getCustomerId())) {
                    coApplicant.setCustomerId(survivingCustomerId);
                    changed = true;
                }
            }
        }
        if (changed) updatedAt = Instant.now();
        return changed;
    }

    public void addDealerDetails(DealerRecord dealerRecord) {
        this.dealerDetails = DealerDetails.builder()
            .dealerId(dealerRecord.dealerId())
            .branchCode(dealerRecord.branchCode())
            .salesPersonId(dealerRecord.salesPersonId())
            .channel(dealerRecord.channel())
            .capturedAt(Instant.now())
            .build();
    }

    public void updateDealerDetails(DealerRecord dealerRecord) {
        addDealerDetails(dealerRecord);
    }

    public void addVehicleDetails(VehicleRecord vehicleRecord) {
        this.vehicleDetails = VehicleDetails.builder()
            .condition(vehicleRecord.condition())
            .vin(vehicleRecord.vehicleIdentifier())
            .year(vehicleRecord.year())
            .manufacturer(vehicleRecord.manufacturer())
            .model(vehicleRecord.model())
            .trim(vehicleRecord.trim())
            .odometerMileage(vehicleRecord.odometerReading())
            .mileageUnit("KM")
            .exteriorColor(vehicleRecord.exteriorColor())
            .msrp(vehicleRecord.msrp())
            .build();
    }

    public void updateVehicleDetails(VehicleRecord vehicleRecord) {
        addVehicleDetails(vehicleRecord);
    }

    public DealerOptionDetails createDealerOptions(DealRecord dealRecord, boolean selected) {
        return DealerOptionDetails.builder()
            .scenarioId(dealRecord.scenarioId())
            .selected(selected)
            .vehicleSellingPrice(dealRecord.vehicleSellingPrice())
            .cashDownPayment(dealRecord.cashDownPayment())
            .requestedTermMonths(dealRecord.requestedTermMonths())
            .dealerProposedApr(dealRecord.dealerProposedApr())
            .dealerMarkupBps(dealRecord.dealerMarkupBps())
            .documentationFee(dealRecord.documentationFee())
            .registrationAndTaxFee(dealRecord.registrationAndTaxFee())
            .tradeInDetails(
                getTradeInDetailsFromRecord(dealRecord.tradeInDetails())
            )
            .ancillaryProductRecords(
                getAncillaryProductFromRecord(dealRecord.ancillaryProductRecords())
            )
            .build();
    }

    public void addDealerOptions(DealerOptionDetails optionDetails) {
        this.dealerOptions.add(optionDetails);
        if (optionDetails.isSelected()) {
            this.selectedDealScenarioId = optionDetails.getScenarioId();
        }
    }

    public void replaceDealerOptions(List<DealerOptionDetails> optionDetails) {
        this.dealerOptions = optionDetails == null ? new ArrayList<>() : new ArrayList<>(optionDetails);
        this.selectedDealScenarioId = this.dealerOptions.stream()
            .filter(DealerOptionDetails::isSelected)
            .map(DealerOptionDetails::getScenarioId)
            .findFirst()
            .orElse(null);
    }

    public void addConsentDetails(ConsentRecord consentRecord) {
        this.consentDetails = ConsentAuditDetails.builder()
            .creditPullConsentGranted(consentRecord.creditPullConsentGranted())
            .eSignConsentGranted(consentRecord.eSignConsentGranted())
            .capturedAt(consentRecord.consentTimestamp())
            .consentIpAddress(consentRecord.consentIpAddress())
            .capturedByUserId(consentRecord.consentRecordedBy())
            .build();
    }

    public void updateConsentDetails(ConsentRecord consentRecord) {
        addConsentDetails(consentRecord);
    }

    public void updateIncomeVerificationFromPayload(IncomeVerifiedPayload payload) {
        if (payload == null) {
            return;
        }

        BigDecimal stated = payload.statedMonthlyIncome();
        String employer = payload.employerName();
        if (primaryApplicant != null && primaryApplicant.getEmployment() != null) {
            if (stated == null) {
                stated = zero(primaryApplicant.getEmployment().getStatedGrossMonthlyIncome())
                    .add(zero(primaryApplicant.getEmployment().getOtherMonthlyIncome()));
            }
            if (employer == null) {
                employer = primaryApplicant.getEmployment().getEmployerName();
            }
        }

        this.incomeVerificationResult = new IncomeVerificationResult(
            payload.applicantType() != null ? payload.applicantType() : "PRIMARY",
            employer,
            stated != null ? stated : BigDecimal.ZERO,
            payload.projectedMonthlyIncome() != null ? payload.projectedMonthlyIncome() : payload.verifiedMonthlyIncome(),
            payload.ytdMonthlyIncome() != null ? payload.ytdMonthlyIncome() : payload.verifiedMonthlyIncome(),
            payload.verifiedMonthlyIncome(),
            payload.variancePercentage() != null ? payload.variancePercentage() : BigDecimal.ZERO,
            payload.toleranceExceeded(),
            payload.verificationStatus() != null
                ? payload.verificationStatus()
                : (payload.toleranceExceeded() ? "VARIANCE_EXCEEDED" : "VERIFIED"),
            payload.dispositionAction() != null
                ? payload.dispositionAction()
                : (payload.toleranceExceeded() ? "ROUTED_TO_MANUAL_REVIEW" : "CLEARED"),
            payload.verifiedAt() != null ? payload.verifiedAt() : Instant.now()
        );
    }

    // ------------------- PRIVATE METHODS ------------------------------------

    private ApplicantDetails.Employment getEmploymentFromApplicant(ApplicantRecord  applicantRecord) {
        if (applicantRecord.employment() == null) {
            return null;
        }
        return ApplicantDetails.Employment.builder()
            .employmentStatus(applicantRecord.employment().employmentStatus())
            .employerName(applicantRecord.employment().employerName())
            .employerPhone(applicantRecord.employment().employerPhone())
            .designation(applicantRecord.employment().designation())
            .monthsOnJob(applicantRecord.employment().monthsOnJob())
            .statedGrossMonthlyIncome(applicantRecord.employment().statedGrossMonthlyIncome())
            .otherMonthlyIncome(applicantRecord.employment().otherMonthlyIncome())
            .build();
    }

    private ApplicantDetails.Address getAddressFromApplicant(ApplicantRecord applicantRecord) {
        if (applicantRecord.currentAddress() == null) {
            return null;
        }
        return ApplicantDetails.Address.builder()
            .addressLine1(applicantRecord.currentAddress().addressLine1())
            .addressLine2(applicantRecord.currentAddress().addressLine2())
            .city(applicantRecord.currentAddress().city())
            .state(applicantRecord.currentAddress().state())
            .country(applicantRecord.currentAddress().country())
            .postalCode(applicantRecord.currentAddress().postalCode())
            .build();
    }

    private ApplicantDetails getApplicantFromRequest(ApplicantRecord applicantRecord, String customerId) {
        return ApplicantDetails.builder()
            .customerId(customerId)
            .firstName(applicantRecord.firstName())
            .lastName(applicantRecord.lastName())
            .taxIdentifier(applicantRecord.taxIdentifier())
            .dateOfBirth(applicantRecord.dateOfBirth())
            .email(applicantRecord.email())
            .mobileNumber(applicantRecord.mobileNumber())
            .monthlyHousingPayment(applicantRecord.monthlyHousingExpense())
            .address(getAddressFromApplicant(applicantRecord))
            .employment(getEmploymentFromApplicant(applicantRecord))
            .build();
    }

    private TradeInDetails getTradeInDetailsFromRecord(TradeInRecord tradeInRecord) {
        if (tradeInRecord == null) {
            return null;
        }
        return TradeInDetails.builder()
            .vehicleIdentifier(tradeInRecord.vehicleIdentifier())
            .year(tradeInRecord.year())
            .manufacturer(tradeInRecord.manufacturer())
            .model(tradeInRecord.model())
            .odometerMileage(tradeInRecord.odometerMileage())
            .allowanceAmount(tradeInRecord.allowanceAmount())
            .payoffAmount(tradeInRecord.payoffAmount())
            .lienholderName(tradeInRecord.lienholderName())
            .build();
    }

    private List<AncillaryProductDetails> getAncillaryProductFromRecord(List<AnciliaryProductRecord> anciliaryProductRecords) {
        List<AncillaryProductDetails> newList = new ArrayList<>();
        if (anciliaryProductRecords == null) {
            return newList;
        }
        for(AnciliaryProductRecord anciliaryProductRecord : anciliaryProductRecords) {
            newList.add(
                AncillaryProductDetails.builder()
                    .code(anciliaryProductRecord.code())
                    .name(anciliaryProductRecord.name())
                    .price(anciliaryProductRecord.price())
                    .build()
            );
        }
        return newList;
    }

}
