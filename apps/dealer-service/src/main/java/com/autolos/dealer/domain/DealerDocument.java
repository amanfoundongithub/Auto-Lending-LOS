package com.autolos.dealer.domain;

import com.autolos.contracts.enums.DealerStatus;
import com.autolos.contracts.enums.DealerTier;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Document(collection = "dealers")
public class DealerDocument {

    @Id
    private String id;

    @Version
    private Long version;

    // Business names
    private String legalBusinessName;
    private String dbaName;

    @Indexed(unique = true)
    private String taxId; // Tax ID for the dealer (GSTIN)

    @Indexed(unique = true)
    private String    licenseNumber;
    private LocalDate licenseExpiryDate;    // License related

    @Indexed
    private DealerStatus status;

    private DealerTier dealerTier;

    private List<RooftopBranch> rooftops = new ArrayList<>();
    private DealerProgramTerms programTerms;
    private SettlementBankAccount settlementAccount;
    private DealerRiskTelemetry riskTelemetry;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    public void addRooftopBranch(RooftopBranch branch) {
        this.rooftops.add(branch);
    }

    public RooftopBranch getRooftopBranch(String rooftopId) {
        List<RooftopBranch> filteredList = this.rooftops
            .stream()
            .filter(rooftop -> Objects.equals(rooftop.getRooftopId(), rooftopId))
            .toList();
        if(filteredList.isEmpty()) {
            return null;
        }
        return filteredList.getFirst();
    }

}
