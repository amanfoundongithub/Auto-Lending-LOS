package com.autolos.customer.domain;

import java.time.Instant;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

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
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;


@Document("customers")
@CompoundIndex(name = "idx_customer_fuzzy_identity", def = "{'phoneNumber': 1, 'dateOfBirth': 1, 'normalizedLastName': 1}")
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class Customer {

    @Id
    private String id;

    @Version
    private Long version;

    @Indexed(unique = true, sparse = true)
    private String taxIdentifier;

    private String firstName;
    private String lastName;
    @Indexed
    private String normalizedLastName;
    private String mergedIntoCustomerId;
    private Instant mergedAt;
    private String mergeAuditReason;

    @Builder.Default
    private Set<String> applicationIds = new HashSet<>();

    @Builder.Default
    private Set<String> activeLoanIds = new HashSet<>();

    @Builder.Default
    private BigDecimal totalActiveExposure = BigDecimal.ZERO;

    @Builder.Default
    private Set<String> processedExposureEventIds = new HashSet<>();

    private Instant exposureUpdatedAt;

    @Builder.Default
    private String identityVerificationStatus = "PENDING";

    @Builder.Default
    private String ofacSanctionsStatus = "PENDING";

    @Builder.Default
    private List<String> email = new ArrayList<>();
    @Builder.Default
    private List<String> phoneNumber = new ArrayList<>();

    private String dateOfBirth;

    @Builder.Default
    private List<Address> address = new ArrayList<>();

    @Builder.Default
    private List<AddressHistoryEntry> previousAddresses = new ArrayList<>();

    @Builder.Default
    private List<Relationship> relationships = new ArrayList<>();

    private CustomerStatus status;

    @Builder.Default
    private boolean isIdentityVerified = false;

    @Builder.Default
    private List<IdentityVerificationDetails> verificationDetails = new ArrayList<>();

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    public void update(
        String firstName,
        String lastName,
        String email,
        String phoneNumber,
        String dateOfBirth,
        String taxIdentifier,
        Address address) {

        this.firstName=firstName;
        this.lastName=lastName;
        this.normalizedLastName=lastName == null ? null : lastName.trim().toUpperCase(java.util.Locale.ROOT);
        this.dateOfBirth=dateOfBirth;
        this.taxIdentifier=taxIdentifier;
        this.updatedAt=Instant.now();

        if(email != null) {
            this.email.add(email.toLowerCase());
        }
        if(phoneNumber != null) {
            this.phoneNumber.add(phoneNumber.toLowerCase());
        }
        if(address != null) {
            this.address.add(address);
        }

    }

    public void initialize() {
        this.status=CustomerStatus.ACTIVE;
        this.createdAt=Instant.now();
        this.updatedAt=this.createdAt;
    }

    public void deactivate() {
        this.status=CustomerStatus.INACTIVE;
        this.updatedAt=Instant.now();
    }

    public void addNewRelation(Relationship relationship) {
        this.relationships.add(relationship);
    }
    public void addNewRelation(String customerId, RelationshipType type) {
        Relationship relationship = new Relationship(
            customerId,
            type,
            Instant.now()
        );
        this.relationships.add(relationship);
    }

    public void upsertRelationship(Relationship relationship) {
        if (relationships == null) {
            relationships = new ArrayList<>();
        }
        for (int i = 0; i < relationships.size(); i++) {
            Relationship existing = relationships.get(i);
            if (Objects.equals(existing.getRelatedToCustomerId(), relationship.getRelatedToCustomerId())
                && Objects.equals(existing.getApplicationId(), relationship.getApplicationId())) {
                relationships.set(i, relationship);
                return;
            }
        }
        relationships.add(relationship);
    }

    public void mergeRelationshipsFrom(List<Relationship> otherRelationships, String duplicateCustomerId) {
        if (otherRelationships == null) return;
        for (Relationship relationship : otherRelationships) {
            if (relationship == null || !hasText(relationship.getRelatedToCustomerId())
                || relationship.getRelatedToCustomerId().equals(id)
                || relationship.getRelatedToCustomerId().equals(duplicateCustomerId)) {
                continue;
            }
            upsertRelationship(relationship);
        }
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

}
