package com.autolos.dealer.mapper;

import com.autolos.contracts.enums.DealerTier;
import com.autolos.dealer.domain.SettlementBankAccount;
import com.autolos.dealer.models.SettlementAccountSetupRequest;

public interface SettlementAccountMapper {
    SettlementBankAccount toBankAccount(SettlementAccountSetupRequest request, DealerTier tier);
}
