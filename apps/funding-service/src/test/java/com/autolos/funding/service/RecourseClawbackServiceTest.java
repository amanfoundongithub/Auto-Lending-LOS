package com.autolos.funding.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.autolos.contracts.dto.EarlyPayoffRequest;
import com.autolos.funding.domain.FundedLoanDocument;
import com.autolos.funding.repository.FundedLoanRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RecourseClawbackServiceTest {

    @Mock
    private FundedLoanRepository repository;

    @InjectMocks
    private RecourseClawbackService service;

    @Test
    void payoffWithinNinetyDaysClawsBackReserve() {
        FundedLoanDocument loan = fundedLoan();
        when(repository.findById("loan-1")).thenReturn(Optional.of(loan));

        var result = service.processEarlyPayoff(
                "loan-1",
                new EarlyPayoffRequest("loan-1", "REFINANCE_EXTERNAL", LocalDate.of(2026, 4, 1),
                        new BigDecimal("10000")));

        assertThat(result.daysActive()).isEqualTo(90);
        assertThat(result.recourseTriggered()).isTrue();
        assertThat(result.clawbackAmountDue()).isEqualByComparingTo("500");
        assertThat(result.ledgerTransactionId()).isNull();
        verify(repository).save(loan);
    }

    @Test
    void payoffAfterNinetyDaysDoesNotClawBackReserve() {
        FundedLoanDocument loan = fundedLoan();
        when(repository.findById("loan-1")).thenReturn(Optional.of(loan));

        var result = service.processEarlyPayoff(
                "loan-1",
                new EarlyPayoffRequest("loan-1", "REFINANCE_EXTERNAL", LocalDate.of(2026, 4, 2),
                        new BigDecimal("10000")));

        assertThat(result.daysActive()).isEqualTo(91);
        assertThat(result.recourseTriggered()).isFalse();
        assertThat(result.clawbackAmountDue()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(result.ledgerTransactionId()).isNull();
    }

    @Test
    void rejectsPathAndBodyLoanIdMismatch() {
        assertThatThrownBy(() -> service.processEarlyPayoff(
                "loan-1",
                new EarlyPayoffRequest("loan-2", "REFINANCE_EXTERNAL", LocalDate.of(2026, 4, 1),
                        new BigDecimal("10000"))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private FundedLoanDocument fundedLoan() {
        FundedLoanDocument loan = new FundedLoanDocument(
                "loan-1", "application-1", "dealer-1", "customer-1", "vin-1",
                new BigDecimal("20000"), new BigDecimal("8.5"), 60, null,
                new BigDecimal("500"), LocalDate.of(2026, 1, 1));
        loan.setRecourseActive(true);
        return loan;
    }
}
