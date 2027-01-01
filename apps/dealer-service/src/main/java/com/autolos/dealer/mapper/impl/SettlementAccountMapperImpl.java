package com.autolos.dealer.mapper.impl;

import com.autolos.contracts.enums.DealerTier;
import com.autolos.dealer.domain.SettlementBankAccount;
import com.autolos.dealer.mapper.SettlementAccountMapper;
import com.autolos.dealer.models.SettlementAccountSetupRequest;
import org.springframework.stereotype.Component;

@Component
public class SettlementAccountMapperImpl implements SettlementAccountMapper {

    @Override
    public SettlementBankAccount toBankAccount(SettlementAccountSetupRequest request, DealerTier tier) {
        return SettlementBankAccount.builder()
            .beneficiaryLegalName(request.beneficiaryLegalName())
            .bankName(request.bankName())
            .accountType(request.accountType())
            .accountNumberMasked(request.rawAccountNumber())
            .accountVaultToken(request.rawAccountNumber())
            .routingOrIfscCode(request.routingOrIfscCode())
            .holdbackReservePercent(tier.getHoldbackReservePercent())
            .pennyDropVerified(false)
            .verifiedAt(null)
            .build();
    }

}
