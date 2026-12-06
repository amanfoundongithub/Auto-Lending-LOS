package com.autolos.document.listener;

import com.autolos.contracts.events.ApplicationDeclinedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.document.service.AdverseActionNoticeService;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.MessagingConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class ApplicationDeclinedListener {

    private static final Logger log = LoggerFactory.getLogger(ApplicationDeclinedListener.class);

    private final AdverseActionNoticeService adverseActionNoticeService;

    public ApplicationDeclinedListener(AdverseActionNoticeService adverseActionNoticeService) {
        this.adverseActionNoticeService = adverseActionNoticeService;
    }

    @RabbitListener(queues = MessagingConstants.QUEUE_DOCUMENT_APPLICATION_DECLINED)
    public void onApplicationDeclined(DomainEvent<ApplicationDeclinedPayload> event) {
        String correlationId = event.correlationId();
        if (correlationId != null && !correlationId.isBlank()) {
            MDC.put(CorrelationIdFilter.MDC_KEY, correlationId);
        }
        try {
            log.info("[RABBITMQ CONSUME] Received ApplicationDeclinedEvent for AppId='{}'", event.payload().applicationId());
            adverseActionNoticeService.generateNotice(event.payload());
        } finally {
            MDC.remove(CorrelationIdFilter.MDC_KEY);
        }
    }
}