package com.autolos.dealer.service;

import com.autolos.contracts.dto.DealerSettlementInstructionsDto;

public interface DealerSettlementService {
    DealerSettlementInstructionsDto getSettlementInstructions(String dealerId);
}
