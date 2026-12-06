package com.autolos.document.listener;

import com.autolos.contracts.events.ApplicationReadyForContractPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.document.service.ContractGenerationService;
import com.autolos.messaging.MessagingConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class ApplicationReadyForContractListener {

    private static final Logger log = LoggerFactory.getLogger(ApplicationReadyForContractListener.class);

    private final ContractGenerationService contractGenerationService;

    public ApplicationReadyForContractListener(ContractGenerationService contractGenerationService) {
        this.contractGenerationService = contractGenerationService;
    }

    @RabbitListener(queues = MessagingConstants.QUEUE_DOCUMENT_READY_FOR_CONTRACT)
    public void onApplicationReadyForContract(DomainEvent<ApplicationReadyForContractPayload> event) {
        log.info("[RABBITMQ CONSUME] Received ApplicationReadyForContractEvent for AppId='{}'", event.payload().applicationId());
        contractGenerationService.generateContract(event.payload());
    }
}