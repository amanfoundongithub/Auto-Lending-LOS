package com.autolos.application.listener;

import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.repository.ApplicationRepository;
import com.autolos.contracts.events.CustomerMergedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.messaging.MessagingConstants;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CustomerMergedListener {

    private final ApplicationRepository applicationRepository;

    @RabbitListener(queues = MessagingConstants.QUEUE_CUSTOMER_MERGED_APPLICATION)
    public void onCustomerMerged(DomainEvent<CustomerMergedPayload> event) {
        CustomerMergedPayload merge = event.payload();
        Map<String, ApplicationDocument> affectedApplications = new LinkedHashMap<>();
        if (merge.applicationIds() != null) {
            for (String applicationId : merge.applicationIds()) {
                if (applicationId == null || applicationId.isBlank()) continue;
                applicationRepository.findById(applicationId)
                    .ifPresent(application -> affectedApplications.put(application.getId(), application));
            }
        }
        applicationRepository.findByPrimaryApplicantCustomerIdOrCoApplicantsCustomerId(
            merge.duplicateCustomerId(), merge.duplicateCustomerId())
            .forEach(application -> affectedApplications.put(application.getId(), application));

        affectedApplications.values().forEach(application -> {
            if (application.replaceCustomerReference(merge.duplicateCustomerId(), merge.survivingCustomerId())) {
                application.setUpdatedAt(Instant.now());
                applicationRepository.save(application);
            }
        });
    }
}
