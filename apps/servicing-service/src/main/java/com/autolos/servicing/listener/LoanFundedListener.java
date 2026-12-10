package com.autolos.servicing.listener;

import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.events.LoanFundedPayload;
import com.autolos.messaging.MessagingConstants;
import com.autolos.servicing.service.LoanServicingService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class LoanFundedListener {
    private final LoanServicingService servicingService;

    public LoanFundedListener(LoanServicingService servicingService) {
        this.servicingService = servicingService;
    }

    @RabbitListener(queues = MessagingConstants.QUEUE_SERVICING_LOAN_FUNDED)
    public void onLoanFunded(DomainEvent<LoanFundedPayload> event) {
        servicingService.openAccount(event.payload());
    }
}
