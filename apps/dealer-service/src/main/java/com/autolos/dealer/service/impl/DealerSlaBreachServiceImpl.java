package com.autolos.dealer.service.impl;

import com.autolos.contracts.events.TitleSlaBreachedPayload;
import com.autolos.dealer.service.DealerSlaBreachService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor
@Service
public class DealerSlaBreachServiceImpl implements DealerSlaBreachService {

    @Override
    public boolean processSlaBreach(TitleSlaBreachedPayload payload) {

        return false;
    }

}
