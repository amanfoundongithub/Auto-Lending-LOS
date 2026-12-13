package com.autolos.document.service.impl;

import com.autolos.contracts.events.CustomerVerificationCompletedPayload;
import com.autolos.contracts.events.CustomerVerificationRequestedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.document.service.CustomerVerificationService;
import com.autolos.document.storage.StorageService;
import com.autolos.messaging.EventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerVerificationServiceImpl implements CustomerVerificationService {

    private final StorageService storageService;
    private final EventPublisher eventPublisher;

    @Override
    public void processVerificationRequest(CustomerVerificationRequestedPayload request, String correlationId) {
        byte[] fileBytes = request.fileBytes();
        String fileName = request.fileName() == null ? "verification-document" : request.fileName();
        String storageKey = storageService.store(
            new ByteArrayInputStream(fileBytes),
            fileBytes.length,
            request.contentType(),
            request.verifyCustomerId(),
            fileName
        );

        CustomerVerificationCompletedPayload payload = new CustomerVerificationCompletedPayload(
            request.verifyCustomerId(),
            request.verifiedBy(),
            request.verificationType(),
            false,
            storageKey
        );
        DomainEvent<CustomerVerificationCompletedPayload> event = DomainEvent.of(
            "CUSTOMER_VERIFICATION_COMPLETED",
            request.verifyCustomerId(),
            correlationId,
            payload
        );

        eventPublisher.publish(event);
        log.info("Stored verification document and published completion for customerId={}", request.verifyCustomerId());
    }
}
