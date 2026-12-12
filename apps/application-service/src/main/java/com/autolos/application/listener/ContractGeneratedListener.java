package com.autolos.application.listener;

import com.autolos.application.service.ApplicationContractService;
import com.autolos.contracts.events.ContractGeneratedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.messaging.MessagingConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ContractGeneratedListener {

    private final ApplicationContractService contractService;

    @RabbitListener(queues = MessagingConstants.QUEUE_APPLICATION_CONTRACT_GENERATED)
    public void onContractGenerated(DomainEvent<ContractGeneratedPayload> event) {

        ContractGeneratedPayload payload = event.payload();
        log.info("[RABBITMQ CONSUME] Received ContractGeneratedEvent: ContractId='{}', AppId='{}', DocId='{}'",
                payload.contractId(), payload.applicationId(), payload.documentId());

        contractService.recordContractGenerated(payload.applicationId(), payload.contractId(), payload.documentId());
    }
}
