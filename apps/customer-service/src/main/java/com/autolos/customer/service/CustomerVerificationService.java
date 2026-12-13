package com.autolos.customer.service;

import com.autolos.contracts.events.CustomerVerificationCompletedPayload;
import com.autolos.customer.model.VerificationRequest;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;

public interface CustomerVerificationService {
    void sendVerificationRequest(VerificationRequest request, MultipartFile file);
    void recordVerificationCompletion(CustomerVerificationCompletedPayload completion, Instant verifiedTimestamp);
}
