package com.autolos.dealer.listener;

import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.events.RecourseClawbackPayload;
import com.autolos.dealer.service.DealerRecourseClawbackService;
import com.autolos.messaging.MessagingConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DealerRecourseClawbackListener {

    private final DealerRecourseClawbackService dealerRecourseClawbackService;

    @RabbitListener(queues = MessagingConstants.QUEUE_DEALER_RECOURSE_CLAWBACK_TRIGGERED)
    public void onRecourseClawbackTriggered(DomainEvent<RecourseClawbackPayload> event) {
        RecourseClawbackPayload payload = event.payload();
        log.info("[RECOURSE CLAWBACK DEALER LISTENER] Received event for trigger of recourse clawback for ${} by dealerId={} at: {}",
            payload.clawbackAmount(),
            payload.dealerId(),
            payload.triggeredAt());
        dealerRecourseClawbackService.performRecourse(event);
    }

}
