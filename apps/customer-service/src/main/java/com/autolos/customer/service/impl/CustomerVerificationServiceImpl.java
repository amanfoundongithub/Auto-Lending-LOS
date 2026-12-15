package com.autolos.customer.service.impl;

import com.autolos.customer.model.VerificationRequest;
import com.autolos.customer.service.CustomerVerificationService;
import com.autolos.contracts.events.CustomerVerificationRequestedPayload;
import com.autolos.contracts.events.CustomerVerificationCompletedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.customer.domain.Customer;
import com.autolos.customer.domain.IdentityVerificationDetails;
import com.autolos.customer.repository.CustomerRepository;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerVerificationServiceImpl implements CustomerVerificationService {

    private final EventPublisher eventPublisher;
    private final CustomerRepository customerRepository;

    @Override
    public void sendVerificationRequest(VerificationRequest request, MultipartFile file) {

        final byte[] fileBytes;
        try {
            fileBytes = file.getBytes();
        } catch (IOException e) {
            throw new IllegalStateException("Could not read customer verification file", e);
        }

        CustomerVerificationRequestedPayload payload = new CustomerVerificationRequestedPayload(
            request.verifiedBy(),
            request.verifyCustomerId(),
            request.verificationType(),
            file.getOriginalFilename(),
            file.getContentType(),
            fileBytes
        );

        DomainEvent<CustomerVerificationRequestedPayload> event = DomainEvent.of(
            "CUSTOMER_VERIFICATION_REQUESTED",
            request.verifyCustomerId(),
            MDC.get(CorrelationIdFilter.MDC_KEY),
            payload
        );

        eventPublisher.publish(event);
        log.info("Queued customer verification request for customerId={}", request.verifyCustomerId());
    }

    @Override
    public void recordVerificationCompletion(CustomerVerificationCompletedPayload completion, Instant verifiedTimestamp) {
        Customer customer = customerRepository.findById(completion.verifyCustomerId())
            .orElseThrow(() -> new IllegalArgumentException(
                "Customer not found for verification completion: " + completion.verifyCustomerId()));

        customer.getVerificationDetails().add(new IdentityVerificationDetails(
            completion.verifiedBy(),
            verifiedTimestamp == null ? Instant.now() : verifiedTimestamp,
            completion.verificationType(),
            completion.verificationResult(),
            completion.storageKey()
        ));
        Instant now = Instant.now();
        boolean identityVerified = customer.getVerificationDetails().stream()
            .anyMatch(details -> details.isValidAt(now));
        customer.setIdentityVerified(identityVerified);
        customer.setIdentityVerificationStatus(identityVerified
            ? "VERIFIED"
            : completion.verificationResult() ? "PENDING" : "FAILED");
        customerRepository.save(customer);
        log.info("Recorded verification completion for customerId={}, verified={}",
            completion.verifyCustomerId(), completion.verificationResult());
    }

}
