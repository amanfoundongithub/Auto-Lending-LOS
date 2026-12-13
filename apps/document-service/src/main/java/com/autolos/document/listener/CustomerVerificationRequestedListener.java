package com.autolos.document.listener;

import com.autolos.contracts.events.CustomerVerificationRequestedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.document.service.CustomerVerificationService;
import com.autolos.messaging.MessagingConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class CustomerVerificationRequestedListener {

    private final CustomerVerificationService customerVerificationService;

    @RabbitListener(queues = MessagingConstants.QUEUE_CUSTOMER_IDENTITY_VERIFICATION)
    public void onCustomerVerificationRequested(DomainEvent<CustomerVerificationRequestedPayload> event) {
        log.info("[RABBITMQ CONSUME] Received customer verification request for customerId='{}'",
            event.payload().verifyCustomerId());
        customerVerificationService.processVerificationRequest(event.payload(), event.correlationId());
    }
}
