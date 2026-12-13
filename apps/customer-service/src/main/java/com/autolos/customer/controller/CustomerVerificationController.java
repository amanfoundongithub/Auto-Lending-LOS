package com.autolos.customer.controller;

import com.autolos.customer.model.VerificationRequest;
import com.autolos.customer.service.CustomerVerificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/customers/verify")
@RequiredArgsConstructor
public class CustomerVerificationController {

    private final CustomerVerificationService verificationService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<String> verify(
        @RequestParam("file")MultipartFile file,
        @Valid @RequestPart("request") VerificationRequest request
    ) {
        verificationService.sendVerificationRequest(request, file);
        return ResponseEntity.status(HttpStatus.ACCEPTED)
            .body("Successfully sent for verification.");
    }

}
