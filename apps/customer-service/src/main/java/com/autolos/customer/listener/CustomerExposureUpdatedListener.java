package com.autolos.customer.listener;

import com.autolos.contracts.events.CustomerExposureUpdatedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.customer.service.CustomerService;
import com.autolos.messaging.MessagingConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class CustomerExposureUpdatedListener {

    private final CustomerService customerService;

    @RabbitListener(queues = MessagingConstants.QUEUE_CUSTOMER_EXPOSURE_UPDATED)
    public void onExposureUpdated(DomainEvent<CustomerExposureUpdatedPayload> event) {
        CustomerExposureUpdatedPayload payload = event.payload();
        log.info("Applying loan exposure snapshot for customerId={}, activeLoans={}",
            payload.customerId(), payload.activeLoanIds().size());
        customerService.applyExposureSnapshot(event.eventId(), payload);
    }
}
