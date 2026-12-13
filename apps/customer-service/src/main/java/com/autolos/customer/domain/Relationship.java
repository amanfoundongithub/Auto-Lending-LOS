package com.autolos.customer.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@AllArgsConstructor
public class Relationship {

    // Customer ID of the person related to
    private String relatedToCustomerId;

    // Relation type
    private RelationshipType relationshipType;

    // Linked at?
    private Instant linkedAt;

}
