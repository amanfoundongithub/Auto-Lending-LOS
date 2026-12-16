package com.autolos.income.domain;

import com.autolos.contracts.enums.IncomeAssessmentStatus;
import com.autolos.contracts.enums.IncomeVerificationMethod;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Document(collection = "income_assessments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IncomeAssessmentDocument {

    @Id
    private String assessmentId;

    @Version
    private Long version;

    @Indexed(unique = true)
    private String applicationId;

    @Indexed
    private IncomeAssessmentStatus status;

    private IncomeVerificationMethod verificationMethod;

    @Builder.Default
    private BigDecimal totalStatedMonthlyIncome = BigDecimal.ZERO;

    @Builder.Default
    private BigDecimal totalQualifyingMonthlyIncome = BigDecimal.ZERO;

    @Builder.Default
    private BigDecimal incomeVariancePercent = BigDecimal.ZERO;

    @Builder.Default
    private List<ApplicantIncomeBreakdown> applicantBreakdowns = new ArrayList<>();

    @Builder.Default
    private CashFlowRiskSignals cashFlowSignals = CashFlowRiskSignals.empty();

    @Builder.Default
    private Set<String> processedEventIds = new HashSet<>();

    private String verifiedBy;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;
}
