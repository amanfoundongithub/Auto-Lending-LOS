package com.autolos.fraud.domain;

import com.autolos.contracts.dto.FraudSignalDto;
import com.autolos.contracts.enums.FraudDisposition;
import com.autolos.contracts.enums.FraudRecommendedAction;
import com.autolos.contracts.enums.FraudRiskLevel;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "fraud_assessments")
public class FraudAssessmentDocument {

    @Id
    private String assessmentId;

    @Indexed(unique = true)
    private String applicationId;

    @Indexed
    private String dealerId;
    private String rooftopId;
    private String primaryCustomerId;

    private int fraudScore;
    private FraudRiskLevel riskLevel;
    private FraudRecommendedAction recommendedAction;
    private FraudDisposition disposition;
    private boolean fundingBlocked;

    @Builder.Default
    private List<FraudSignalDto> triggeredSignals = new ArrayList<>();

    private String caseId;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;
}
