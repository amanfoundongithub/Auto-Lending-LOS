package com.autolos.dealer.service.impl;

import com.autolos.contracts.enums.DealerStatus;
import com.autolos.contracts.enums.DealerTier;
import com.autolos.dealer.domain.*;
import com.autolos.dealer.models.OnboardDealerRequest;
import com.autolos.dealer.repository.DealerRepository;
import com.autolos.dealer.service.DealerOnboardingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DealerOnboardingServiceImpl implements DealerOnboardingService {

    private final DealerRepository repository;

    @Override
    public DealerDocument onboard(OnboardDealerRequest request) {

        if(repository.existsByTaxIdOrLicenseNumber(request.taxId(), request.dealerLicenseNumber())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A resource with the given taxId or License Number already exists.");
        }

        if(request.licenseExpiryDate().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The license expiry date is already expired.");
        }

        DealerTier tier = request.dealerTier() != null ? request.dealerTier() : DealerTier.STANDARD;
        DealerProgramTerms programTerms = request.customProgramTerms() != null ?
            request.customProgramTerms() :
            DealerProgramTerms.fromTierDefaults(tier, LocalDate.now());

        SettlementBankAccount bankAccount = SettlementBankAccount.builder()
            .beneficiaryLegalName(request.settlementAccount().beneficiaryLegalName())
            .bankName(request.settlementAccount().bankName())
            .accountType(request.settlementAccount().accountType())
            .accountNumberMasked(request.settlementAccount().rawAccountNumber())
            .accountVaultToken(request.settlementAccount().rawAccountNumber())  // TODO: Replace with tokenized account vault
            .routingOrIfscCode(request.settlementAccount().routingOrIfscCode())
            .holdbackReservePercent(tier.getHoldbackReservePercent())
            .pennyDropVerified(false)
            .verifiedAt(null)
            .build();

        String dealerId = "DLR-" + request.stateCode() + "-" + UUID.randomUUID().toString().substring(0, 10);

        DealerDocument dealerDocument = DealerDocument.builder()
            .id(dealerId)
            .legalBusinessName(request.legalBusinessName())
            .dbaName(request.dbaName())
            .taxId(request.taxId())
            .licenseNumber(request.dealerLicenseNumber())
            .licenseExpiryDate(request.licenseExpiryDate())
            .status(DealerStatus.ACTIVE)
            .dealerTier(tier)
            .rooftops(List.of())              // TODO: Add actual rooftop mapping
            .programTerms(programTerms)
            .settlementAccount(bankAccount)
            .riskTelemetry(DealerRiskTelemetry.init())
            .build();

        return repository.save(dealerDocument);
    }


}
