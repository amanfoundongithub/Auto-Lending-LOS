package com.autolos.servicing.controller;

import com.autolos.servicing.domain.LoanAccount;
import com.autolos.servicing.service.LoanServicingService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/servicing/loans")
public class LoanServicingController {
    private final LoanServicingService servicingService;

    public LoanServicingController(LoanServicingService servicingService) {
        this.servicingService = servicingService;
    }

    @GetMapping("/{loanId}")
    public LoanAccount getAccount(@PathVariable String loanId) {
        return servicingService.getAccount(loanId);
    }

    @PostMapping("/{loanId}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public LoanAccount postPayment(@PathVariable String loanId, @Valid @RequestBody PaymentRequest request) {
        return servicingService.postPayment(loanId, request.amount(), request.paymentDate());
    }

    public record PaymentRequest(@DecimalMin(value = "0.01", message = "Payment amount must be positive") BigDecimal amount,
                                 LocalDate paymentDate) {}
}
