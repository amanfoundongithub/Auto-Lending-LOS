package com.autolos.application.domain;

import com.autolos.contracts.enums.ApplicationStatus;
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

    @Indexed
    private Instant expiresAt;

    public ApplicationDocument(String applicationId, String idempotencyKey) {
        this.id = applicationId;
        this.idempotencyKey = idempotencyKey;
        this.status = ApplicationStatus.DRAFT;
        this.expiresAt = Instant.now().plus(14, ChronoUnit.DAYS);
    }

    public void addPrimaryApplicant(ApplicantRecord applicantRecord) {
        this.primaryApplicant = getApplicantFromRequest(applicantRecord);
    }

    public void updatePrimaryApplicant(ApplicantRecord applicantRecord) {
        addPrimaryApplicant(applicantRecord);
    }

    public void addCoApplicant(ApplicantRecord applicantRecord) {
        this.coApplicants.add(getApplicantFromRequest(applicantRecord));
    }

    public void replaceCoApplicants(List<ApplicantRecord> applicantRecords) {
        this.coApplicants = new ArrayList<>();
        if (applicantRecords != null) {
            for (ApplicantRecord applicantRecord : applicantRecords) {
                addCoApplicant(applicantRecord);
            }
        }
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

    // ------------------- PRIVATE METHODS ------------------------------------

    private ApplicantDetails.Employment getEmploymentFromApplicant(ApplicantRecord  applicantRecord) {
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
        return ApplicantDetails.Address.builder()
            .addressLine1(applicantRecord.currentAddress().addressLine1())
            .addressLine2(applicantRecord.currentAddress().addressLine2())
            .city(applicantRecord.currentAddress().city())
            .state(applicantRecord.currentAddress().state())
            .country(applicantRecord.currentAddress().country())
            .postalCode(applicantRecord.currentAddress().postalCode())
            .build();
    }

    private ApplicantDetails getApplicantFromRequest(ApplicantRecord applicantRecord) {
        return ApplicantDetails.builder()
            .firstName(applicantRecord.firstName())
            .lastName(applicantRecord.lastName())
            .taxIdentifier(applicantRecord.taxIdentifier())
            .dateOfBirth(applicantRecord.dateOfBirth())
            .email(applicantRecord.email())
            .mobileNumber(applicantRecord.mobileNumber())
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
