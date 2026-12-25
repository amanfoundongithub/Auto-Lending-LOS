package com.autolos.dealer.service.impl;

import com.autolos.contracts.events.TitleSlaBreachedPayload;
import com.autolos.dealer.service.DealerSlaBreachService;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor
@Service
public class DealerSlaBreachServiceImpl implements DealerSlaBreachService {

    @Getter
    @Value("${sla-breach.probation-threshold}")
    private int slaBreachProbationThreshold;

    @Getter
    @Value("${sla-breach.suspension-threshold}")
    private int slaBreachSuspensionThreshold;

    @Override
    public boolean processSlaBreach(TitleSlaBreachedPayload payload) {

        return false;
    }

}
