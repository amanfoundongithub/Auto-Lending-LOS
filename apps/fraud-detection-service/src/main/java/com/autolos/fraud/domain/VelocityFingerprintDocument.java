package com.autolos.fraud.domain;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "velocity_fingerprints")
@CompoundIndex(name = "type_hash_recorded_idx", def = "{'attributeType': 1, 'attributeHash': 1, 'recordedAt': -1}")
public class VelocityFingerprintDocument {

    @Id
    private String id;

    private String attributeType;      // SSN, VIN, PHONE, EMAIL
    private String attributeHash;      // SHA-256 of normalized attribute
    private String partyRole;          // PRIMARY, CO_APPLICANT, COLLATERAL
    private String applicationId;
    private String dealerId;

    @Indexed(expireAfter = "90d")
    private Instant recordedAt;
}
