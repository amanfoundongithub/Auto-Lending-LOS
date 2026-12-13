package com.autolos.customer.listener;

import com.autolos.contracts.events.CustomerVerificationCompletedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.customer.service.CustomerVerificationService;
import com.autolos.messaging.MessagingConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class CustomerVerificationCompletedListener {

    private final CustomerVerificationService customerVerificationService;

    @RabbitListener(queues = MessagingConstants.QUEUE_CUSTOMER_IDENTITY_VERIFICATION_COMPLETED)
    public void onCustomerVerificationCompleted(DomainEvent<CustomerVerificationCompletedPayload> event) {
        log.info("[RABBITMQ CONSUME] Received customer verification completion for customerId='{}'",
            event.payload().verifyCustomerId());
        customerVerificationService.recordVerificationCompletion(event.payload(), event.timestamp());
    }
}
