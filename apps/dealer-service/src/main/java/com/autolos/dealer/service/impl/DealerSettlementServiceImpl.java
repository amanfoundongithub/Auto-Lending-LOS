package com.autolos.dealer.service.impl;

import com.autolos.contracts.dto.DealerSettlementInstructionsDto;
import com.autolos.dealer.domain.DealerDocument;
import com.autolos.dealer.domain.DealerRiskTelemetry;
import com.autolos.contracts.enums.DealerStatus;
import com.autolos.dealer.domain.SettlementBankAccount;
import com.autolos.dealer.repository.DealerRepository;
import com.autolos.dealer.service.DealerSettlementService;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class DealerSettlementServiceImpl implements DealerSettlementService {

    private final DealerRepository dealerRepository;

    @Override
    public DealerSettlementInstructionsDto getSettlementInstructions(String dealerId) {
        DealerDocument dealer = dealerRepository.findById(dealerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dealer not found"));

        if (dealer.getStatus() == DealerStatus.SUSPENDED || dealer.getStatus() == DealerStatus.TERMINATED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Disbursements frozen: dealer status is " + dealer.getStatus());
        }

        SettlementBankAccount bank = dealer.getSettlementAccount();
        if (bank == null || !bank.isPennyDropVerified()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Dealer settlement bank account is unverified");
        }
        if (isBlank(bank.getBeneficiaryLegalName()) || isBlank(bank.getBankName())
                || isBlank(bank.getAccountVaultToken()) || isBlank(bank.getRoutingOrIfscCode())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Dealer settlement bank instructions are incomplete");
        }

        DealerRiskTelemetry telemetry = dealer.getRiskTelemetry();
        BigDecimal epoClawbackBalance = telemetry == null || telemetry.getEpoClawbackBalance() == null
            ? BigDecimal.ZERO : telemetry.getEpoClawbackBalance();

        return new DealerSettlementInstructionsDto(
            dealer.getId(),
            bank.getBeneficiaryLegalName(),
            bank.getBankName(),
            bank.getAccountVaultToken(),
            bank.getRoutingOrIfscCode(),
            bank.getHoldbackReservePercent() == null ? BigDecimal.ZERO : bank.getHoldbackReservePercent(),
            epoClawbackBalance.max(BigDecimal.ZERO));
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
