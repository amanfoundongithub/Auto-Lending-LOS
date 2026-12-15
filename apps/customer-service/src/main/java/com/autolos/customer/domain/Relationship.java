package com.autolos.customer.domain;

import com.autolos.contracts.enums.CustomerRelationshipType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Relationship {

    // Customer ID of the person related to
    private String relatedToCustomerId;

    // Relation type
    private CustomerRelationshipType relationshipType;

    private String applicationId;

    private boolean active;

    // Linked at?
    private Instant linkedAt;

    /** Backward-compatible constructor for legacy relationship creation. */
    public Relationship(String relatedToCustomerId, RelationshipType relationshipType, Instant linkedAt) {
        this(relatedToCustomerId, mapLegacyType(relationshipType), null, true, linkedAt);
    }

    private static CustomerRelationshipType mapLegacyType(RelationshipType type) {
        if (type == null) return CustomerRelationshipType.OTHER;
        return switch (type) {
            case SPOUSE -> CustomerRelationshipType.SPOUSE;
            case MOTHER, FATHER -> CustomerRelationshipType.PARENT;
            case DAUGHTER, SON -> CustomerRelationshipType.CHILD;
            case OTHER -> CustomerRelationshipType.OTHER;
        };
    }

}
