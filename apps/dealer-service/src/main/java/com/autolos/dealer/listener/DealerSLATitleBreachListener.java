package com.autolos.dealer.listener;

import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.events.TitleSlaBreachedPayload;
import com.autolos.dealer.service.DealerSlaBreachService;
import com.autolos.messaging.MessagingConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DealerSLATitleBreachListener {

    private final DealerSlaBreachService dealerSlaBreachService;

    @RabbitListener(queues = MessagingConstants.QUEUE_DEALER_TITLE_SLA_BREACHED)
    public void titleSLABeached(
        DomainEvent<TitleSlaBreachedPayload> event
    ) {
        TitleSlaBreachedPayload payload = event.payload();
        log.info("[TITLE SLA BREACH LISTENER] Received event to record title sla breach for dealerId={} for vin: {} at: {}",
            payload.dealerId(),
            payload.vin(),
            payload.breachedAt());
        dealerSlaBreachService.processSlaBreach(event);
    }

}
