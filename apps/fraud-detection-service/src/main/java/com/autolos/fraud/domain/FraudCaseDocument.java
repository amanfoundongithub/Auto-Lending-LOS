package com.autolos.fraud.domain;

import com.autolos.contracts.dto.FraudSignalDto;
import com.autolos.contracts.enums.FraudDisposition;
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
@Document(collection = "fraud_cases")
public class FraudCaseDocument {

    @Id
    private String caseId;

    @Indexed(unique = true)
    private String applicationId;
    private String dealerId;
    private int fraudScore;

    @Indexed
    private FraudDisposition status;

    @Builder.Default
    private List<FraudSignalDto> signals = new ArrayList<>();

    private String resolvedByUserId;
    private String analystNotes;
    private boolean entityBlacklisted;
    private Instant resolvedAt;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;
}
