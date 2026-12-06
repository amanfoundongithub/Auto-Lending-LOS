package com.autolos.application.listener;

import com.autolos.application.domain.LoanApplicationDocument;
import com.autolos.application.repository.LoanApplicationRepository;
import com.autolos.contracts.events.AdverseActionGeneratedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.MessagingConstants;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class AdverseActionGeneratedListener {

    private static final Logger log = LoggerFactory.getLogger(AdverseActionGeneratedListener.class);

    private final LoanApplicationRepository repository;

    public AdverseActionGeneratedListener(LoanApplicationRepository repository) {
        this.repository = repository;
    }

    @RabbitListener(queues = MessagingConstants.QUEUE_APPLICATION_ADVERSE_ACTION_GENERATED)
    public void onAdverseActionGenerated(DomainEvent<AdverseActionGeneratedPayload> event) {
        String correlationId = event.correlationId();
        if (correlationId != null && !correlationId.isBlank()) {
            MDC.put(CorrelationIdFilter.MDC_KEY, correlationId);
        }
        try {
            AdverseActionGeneratedPayload payload = event.payload();
            LoanApplicationDocument doc = repository.findById(payload.applicationId()).orElse(null);
            if (doc != null) {
                doc.setAdverseActionNoticeId(payload.adverseActionNoticeId());
                doc.setAdverseActionGeneratedAt(payload.generatedAt());
                doc.setUpdatedAt(Instant.now());
                repository.save(doc);
                log.info("[AAN ATTACHED] AppId='{}', NoticeId='{}'", payload.applicationId(), payload.adverseActionNoticeId());
            }
        } finally {
            MDC.remove(CorrelationIdFilter.MDC_KEY);
        }
    }
}