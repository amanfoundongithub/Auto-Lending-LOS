package com.autolos.application.listener;

import com.autolos.application.service.ApplicationFundingService;
import com.autolos.application.service.LoanApplicationService;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.events.LoanFundedPayload;
import com.autolos.messaging.MessagingConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@RequiredArgsConstructor
@Component
public class LoanFundedListener {

    private final ApplicationFundingService fundingService;

    @RabbitListener(queues = MessagingConstants.QUEUE_APPLICATION_LOAN_FUNDED)
    public void onLoanFunded(DomainEvent<LoanFundedPayload> event) {

        LoanFundedPayload payload = event.payload();
        log.info("[RABBITMQ CONSUME] Received LoanFundedEvent: LoanId='{}', AppId='{}'",
                payload.loanId(), payload.applicationId());

        fundingService.recordLoanFunded(payload.applicationId(), payload.loanId(), payload.fundedAt());
    }
}
