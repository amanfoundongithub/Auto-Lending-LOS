package com.autolos.application.mapper.impl;

import com.autolos.application.domain.LoanApplicationDocument;
import com.autolos.application.domain.AncillaryProductDetails;
import com.autolos.application.domain.ApplicantDetails;
import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.domain.DealerOptionDetails;
import com.autolos.application.domain.TradeInDetails;
import com.autolos.application.domain.VehicleDetails;
import com.autolos.application.mapper.ApplicationMapper;
import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.models.CreateApplicationRequest;
import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.dto.DealStructureDto;
import com.autolos.contracts.dto.TilaFeeDto;
import com.autolos.contracts.dto.TradeInDetailsDto;
import com.autolos.contracts.dto.VehicleDto;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.enums.VehicleCondition;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.SubmissionApplicantDetails;
import com.autolos.contracts.events.SubmissionConsentDetails;
import com.autolos.contracts.events.SubmissionDealScenario;
import com.autolos.contracts.events.SubmissionDealerDetails;
import com.autolos.contracts.events.SubmissionVehicleDetails;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class ApplicationMapperImpl implements ApplicationMapper {

    @Override
    public LoanApplicationDocument toDocument(CreateApplicationRequest request, String applicationId, String customerId) {
        return new LoanApplicationDocument(
            applicationId,
            request.dealerId(),
            customerId,
            ApplicationStatus.DRAFT,
            request.primaryApplicant(),
            request.coApplicant(),
            request.vehicle(),
            request.dealStructure(),
            null,
            Instant.now(),
            Instant.now());
    }

    @Override
    public ApplicationResponse toResponse(LoanApplicationDocument doc) {
        return new ApplicationResponse(
            doc.getId(),
            doc.getDealerId(),
            doc.getCustomerId(),
            doc.getStatus(),
            doc.getPrimaryApplicant(),
            doc.getCoApplicant(),
            doc.getVehicle(),
            doc.getDealStructure(),
            doc.getSnapshot(),
            doc.getStipulations(),
            doc.getActiveCounterOffer(),
            doc.getAdverseActionNoticeId(),
            doc.getAdverseActionGeneratedAt(),
            doc.getContractId(),
            doc.getContractDocumentId(),
            doc.getPrimarySignatureRecord(),
            doc.getCoApplicantSignatureRecord(),
            doc.getRateLockExpiresAt(),
            doc.getApplicationExpiresAt(),
            doc.getUnderwriterOverrides(),
            doc.getIncomeVerificationResult(),
            doc.getLoanId(),
            doc.getFundedAt(),
            doc.getCreatedAt()
        );
    }

    @Override
    public ApplicationResponse toResponse(ApplicationDocument doc) {
        DealerOptionDetails selectedOption = findSelectedOption(doc);
        return new ApplicationResponse(
            doc.getId(),
            doc.getDealerDetails() == null ? null : doc.getDealerDetails().getDealerId(),
            doc.getPrimaryApplicant() == null ? null : doc.getPrimaryApplicant().getCustomerId(),
            doc.getStatus(),
            toApplicantDto(doc.getPrimaryApplicant()),
            doc.getCoApplicants() == null || doc.getCoApplicants().isEmpty()
                ? null : toApplicantDto(doc.getCoApplicants().get(0)),
            toVehicleDto(doc.getVehicleDetails(), selectedOption),
            toDealStructureDto(selectedOption),
            doc.getUnderwritingSnapshot(),
            doc.getStipulations(),
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            doc.getExpiresAt(),
            null,
            null,
            null,
            null,
            doc.getCreatedAt());
    }

    @Override
    public ApplicationSubmittedPayload toSubmittedPayload(ApplicationDocument doc, DealerOptionDetails selectedOption) {
        List<ApplicantDetails> coApplicants = doc.getCoApplicants() == null ? List.of() : doc.getCoApplicants();
        List<DealerOptionDetails> scenarios = doc.getDealerOptions() == null ? List.of() : doc.getDealerOptions();
        ApplicantDetails primary = doc.getPrimaryApplicant();
        List<ApplicantDto> coApplicantDtos = coApplicants.stream().map(this::toApplicantDto).toList();
        List<SubmissionApplicantDetails> coApplicantDetails = coApplicants.stream()
            .map(this::toApplicantDetails).toList();
        List<SubmissionDealScenario> scenarioDetails = scenarios.stream()
            .map(this::toSubmissionDealScenario).toList();
        return new ApplicationSubmittedPayload(
            doc.getId(),
            doc.getDealerDetails().getDealerId(),
            primary.getCustomerId(),
            toApplicantDto(primary),
            coApplicantDtos.isEmpty() ? null : coApplicantDtos.get(0),
            toVehicleDto(doc.getVehicleDetails(), selectedOption),
            toDealStructureDto(selectedOption),
            coApplicantDtos,
            toApplicantDetails(primary),
            coApplicantDetails,
            toSubmissionDealerDetails(doc),
            toSubmissionVehicleDetails(doc.getVehicleDetails()),
            scenarioDetails,
            doc.getSelectedDealScenarioId(),
            toSubmissionConsentDetails(doc),
            doc.getSubmittedAt(),
            doc.getSubmittedByUserId());
    }

    private SubmissionApplicantDetails toApplicantDetails(ApplicantDetails applicant) {
        if (applicant == null) return null;
        ApplicantDetails.Address address = applicant.getAddress();
        ApplicantDetails.Employment employment = applicant.getEmployment();
        return new SubmissionApplicantDetails(
            applicant.getCustomerId(), applicant.getFirstName(), applicant.getLastName(),
            applicant.getDateOfBirth(), applicant.getTaxIdentifier(), applicant.getEmail(),
            applicant.getMobileNumber(), applicant.getMonthlyHousingPayment(),
            address == null ? null : new SubmissionApplicantDetails.Address(
                address.getAddressLine1(), address.getAddressLine2(), address.getCity(),
                address.getState(), address.getCountry(), address.getPostalCode()),
            employment == null ? null : new SubmissionApplicantDetails.Employment(
                employment.getEmploymentStatus(), employment.getEmployerName(), employment.getEmployerPhone(),
                employment.getDesignation(), employment.getMonthsOnJob(), employment.getStatedGrossMonthlyIncome(),
                employment.getOtherMonthlyIncome(), employment.getVerifiedGrossMonthlyIncome()));
    }

    private SubmissionVehicleDetails toSubmissionVehicleDetails(VehicleDetails vehicle) {
        if (vehicle == null) return null;
        return new SubmissionVehicleDetails(vehicle.getCondition(), vehicle.getVin(), vehicle.getYear(),
            vehicle.getManufacturer(), vehicle.getModel(), vehicle.getTrim(), vehicle.getOdometerMileage(),
            vehicle.getMileageUnit(), vehicle.getExteriorColor(), vehicle.getMsrp(),
            vehicle.getVerifiedBookValue(), vehicle.getValuationCapturedAt());
    }

    private SubmissionDealerDetails toSubmissionDealerDetails(ApplicationDocument doc) {
        var dealer = doc.getDealerDetails();
        if (dealer == null) return null;
        return new SubmissionDealerDetails(dealer.getDealerId(), dealer.getBranchCode(),
            dealer.getDealerTierAtSubmission(), dealer.getMaxMarkupBpsAtSubmission(),
            dealer.getReserveSplitPercentAtSubmission(), dealer.getSalesPersonId(), dealer.getChannel(),
            dealer.getCapturedAt());
    }

    private SubmissionDealScenario toSubmissionDealScenario(DealerOptionDetails option) {
        TradeInDetails tradeIn = option.getTradeInDetails();
        List<SubmissionDealScenario.SubmissionAncillaryProduct> products = option.getAncillaryProductRecords() == null
            ? List.of()
            : option.getAncillaryProductRecords().stream()
                .map(product -> new SubmissionDealScenario.SubmissionAncillaryProduct(
                    product.getCode(), product.getName(), product.getPrice()))
                .toList();
        return new SubmissionDealScenario(
            option.getScenarioId(), option.isSelected(), option.getVehicleSellingPrice(),
            option.getCashDownPayment(), option.getRequestedTermMonths(), option.getDealerProposedApr(),
            option.getDealerMarkupBps(), option.getDocumentationFee(), option.getRegistrationAndTaxFee(),
            tradeIn == null ? null : new SubmissionDealScenario.SubmissionTradeInDetails(
                tradeIn.getVehicleIdentifier(), tradeIn.getYear(), tradeIn.getManufacturer(), tradeIn.getModel(),
                tradeIn.getOdometerMileage(), tradeIn.getAllowanceAmount(), tradeIn.getPayoffAmount(),
                tradeIn.getLienholderName()),
            products, option.getNetTradeInEquity(), option.getTotalAncillaryAmount(), option.getNetAmountFinanced(),
            option.getEstimatedMonthlyPayment(), option.getPreliminaryLtvPercent(),
            option.getPreliminaryPtiPercent(), option.getPreliminaryDtiPercent(), toDealStructureDto(option));
    }

    private SubmissionConsentDetails toSubmissionConsentDetails(ApplicationDocument doc) {
        var consent = doc.getConsentDetails();
        if (consent == null) return null;
        List<SubmissionConsentDetails.ApplicantConsent> consents = consent.getApplicantConsents() == null
            ? List.of()
            : consent.getApplicantConsents().stream()
                .map(item -> new SubmissionConsentDetails.ApplicantConsent(
                    item.getCustomerId(), item.getRole(), item.isCreditPullAuthorized(), item.isESignAuthorized(),
                    item.getVerificationMethod(), item.getAuthorizedAt(), item.getIpAddress()))
                .toList();
        return new SubmissionConsentDetails(consent.isCreditPullConsentGranted(), consent.isESignConsentGranted(),
            consent.isKycDataSharingGranted(), consent.isPrivacyPolicyAccepted(), consent.getDisclosureVersion(),
            consent.getDisclosureTextSha256(), consent.getCapturedAt(), consent.getConsentIpAddress(),
            consent.getUserAgent(), consent.getCaptureChannel(), consent.getCapturedByUserId(), consents);
    }

    private DealerOptionDetails findSelectedOption(ApplicationDocument doc) {
        if (doc.getDealerOptions() == null) return null;
        return doc.getDealerOptions().stream().filter(DealerOptionDetails::isSelected).findFirst().orElse(null);
    }

    private ApplicantDto toApplicantDto(ApplicantDetails applicant) {
        if (applicant == null) return null;
        ApplicantDetails.Employment employment = applicant.getEmployment();
        BigDecimal income = employment == null ? null : zeroIfNull(employment.getStatedGrossMonthlyIncome())
            .add(zeroIfNull(employment.getOtherMonthlyIncome()));
        return new ApplicantDto(
            applicant.getCustomerId(), applicant.getFirstName(), applicant.getLastName(),
            applicant.getDateOfBirth(), applicant.getTaxIdentifier(), applicant.getEmail(),
            applicant.getMobileNumber(), income,
            zeroIfNull(applicant.getMonthlyHousingPayment()),
            employment == null ? null : employment.getEmployerName(),
            employment == null ? null : employment.getMonthsOnJob());
    }

    private VehicleDto toVehicleDto(VehicleDetails vehicle, DealerOptionDetails option) {
        if (vehicle == null) return null;
        VehicleCondition condition = null;
        if (vehicle.getCondition() != null) {
            try {
                condition = VehicleCondition.valueOf(vehicle.getCondition().toUpperCase());
            } catch (IllegalArgumentException ignored) {
                condition = VehicleCondition.USED;
            }
        }
        BigDecimal price = option != null && option.getVehicleSellingPrice() != null
            ? option.getVehicleSellingPrice() : vehicle.getMsrp();
        return new VehicleDto(vehicle.getVin(), vehicle.getManufacturer(), vehicle.getModel(), vehicle.getYear(),
            vehicle.getTrim(), vehicle.getOdometerMileage() == null ? 0 : vehicle.getOdometerMileage().intValue(),
            condition, price);
    }

    private DealStructureDto toDealStructureDto(DealerOptionDetails option) {
        if (option == null) return null;
        TradeInDetails tradeIn = option.getTradeInDetails();
        TradeInDetailsDto tradeInDto = tradeIn == null ? null : new TradeInDetailsDto(
            tradeIn.getVehicleIdentifier(), tradeIn.getManufacturer(), tradeIn.getModel(), tradeIn.getYear(),
            tradeIn.getOdometerMileage() == null ? 0 : tradeIn.getOdometerMileage().intValue(),
            tradeIn.getAllowanceAmount(), tradeIn.getPayoffAmount(), tradeIn.getLienholderName(), null);
        BigDecimal gap = BigDecimal.ZERO;
        BigDecimal warranty = BigDecimal.ZERO;
        List<TilaFeeDto> fees = new ArrayList<>();
        fees.add(new TilaFeeDto("Documentation fee", option.getDocumentationFee(), "DEALER", true));
        fees.add(new TilaFeeDto("Registration and tax fee", option.getRegistrationAndTaxFee(), "GOVERNMENT", true));
        if (option.getAncillaryProductRecords() != null) {
            for (AncillaryProductDetails product : option.getAncillaryProductRecords()) {
                if (product.getCode() != null && product.getCode().equalsIgnoreCase("GAP")) {
                    gap = gap.add(zeroIfNull(product.getPrice()));
                } else {
                    warranty = warranty.add(zeroIfNull(product.getPrice()));
                }
            }
        }
        BigDecimal markupRate = BigDecimal.valueOf(option.getDealerMarkupBps()).movePointLeft(2);
        BigDecimal ancillaryTotal = gap.add(warranty);
        BigDecimal negativeEquity = tradeIn == null ? BigDecimal.ZERO
            : zeroIfNull(tradeIn.getPayoffAmount()).subtract(zeroIfNull(tradeIn.getAllowanceAmount())).max(BigDecimal.ZERO);
        BigDecimal loanBeforeGapAndNegativeEquity = zeroIfNull(option.getNetAmountFinanced())
            .subtract(ancillaryTotal)
            .subtract(negativeEquity);
        return new DealStructureDto(
            loanBeforeGapAndNegativeEquity, option.getCashDownPayment(),
            tradeIn == null ? null : tradeIn.getAllowanceAmount(),
            tradeIn == null ? null : tradeIn.getPayoffAmount(), tradeInDto,
            option.getRequestedTermMonths(), gap, warranty, markupRate, fees);
    }

    private BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

}
