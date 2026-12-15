package com.autolos.servicing.listener;

import com.autolos.contracts.events.CustomerMergedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.messaging.MessagingConstants;
import com.autolos.servicing.service.LoanServicingService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class CustomerMergedListener {

    private final LoanServicingService servicingService;

    public CustomerMergedListener(LoanServicingService servicingService) {
        this.servicingService = servicingService;
    }

    @RabbitListener(queues = MessagingConstants.QUEUE_CUSTOMER_MERGED_SERVICING)
    public void onCustomerMerged(DomainEvent<CustomerMergedPayload> event) {
        servicingService.reassignCustomerLoans(event.payload());
    }
}
