package com.autolos.application.listener;

import com.autolos.application.service.LoanApplicationService;
import com.autolos.contracts.events.ContractGeneratedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.messaging.MessagingConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class ContractGeneratedListener {

    private static final Logger log = LoggerFactory.getLogger(ContractGeneratedListener.class);

    private final LoanApplicationService applicationService;

    public ContractGeneratedListener(LoanApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @RabbitListener(queues = MessagingConstants.QUEUE_APPLICATION_CONTRACT_GENERATED)
    public void onContractGenerated(DomainEvent<ContractGeneratedPayload> event) {
        ContractGeneratedPayload payload = event.payload();
        log.info("[RABBITMQ CONSUME] Received ContractGeneratedEvent: ContractId='{}', AppId='{}', DocId='{}'",
                payload.contractId(), payload.applicationId(), payload.documentId());

        applicationService.recordContractGenerated(payload.applicationId(), payload.contractId(), payload.documentId());
    }
}