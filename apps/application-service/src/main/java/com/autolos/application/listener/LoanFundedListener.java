package com.autolos.application.listener;

import com.autolos.application.service.LoanApplicationService;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.events.LoanFundedPayload;
import com.autolos.messaging.MessagingConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class LoanFundedListener {

    private static final Logger log = LoggerFactory.getLogger(LoanFundedListener.class);

    private final LoanApplicationService applicationService;

    public LoanFundedListener(LoanApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @RabbitListener(queues = MessagingConstants.QUEUE_APPLICATION_LOAN_FUNDED)
    public void onLoanFunded(DomainEvent<LoanFundedPayload> event) {
        LoanFundedPayload payload = event.payload();
        log.info("[RABBITMQ CONSUME] Received LoanFundedEvent: LoanId='{}', AppId='{}'",
                payload.loanId(), payload.applicationId());

        applicationService.recordLoanFunded(payload.applicationId(), payload.loanId(), payload.fundedAt());
    }
}