package com.autolos.funding.listener;

import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.events.FundingRequestedPayload;
import com.autolos.funding.service.DisbursementService;
import com.autolos.messaging.MessagingConstants;
import com.autolos.web.filter.CorrelationIdFilter;
import org.slf4j.MDC;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class FundingRequestedListener {

    private static final Logger log = LoggerFactory.getLogger(FundingRequestedListener.class);

    private final DisbursementService disbursementService;

    public FundingRequestedListener(DisbursementService disbursementService) {
        this.disbursementService = disbursementService;
    }

    @RabbitListener(queues = MessagingConstants.QUEUE_FUNDING_EXECUTION)
    public void onFundingRequested(DomainEvent<FundingRequestedPayload> event) {
        String correlationId = event.correlationId();
        if (correlationId != null && !correlationId.isBlank()) {
            MDC.put(CorrelationIdFilter.MDC_KEY, correlationId);
        }
        try {
            log.info("[RABBITMQ CONSUME] Received FundingRequestedEvent for AppId='{}'",
                    event.payload().applicationId());
            disbursementService.processDisbursement(event.payload());
        } finally {
            MDC.remove(CorrelationIdFilter.MDC_KEY);
        }
    }
}