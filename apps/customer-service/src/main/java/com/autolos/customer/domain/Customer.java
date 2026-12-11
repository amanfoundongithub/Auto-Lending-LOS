package com.autolos.customer.domain;

import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;


/**
 * Defines the customer table in mongodb, uses Lombok for getters and setters
 * and constructor definitions.
 *
 */
@Document("customers")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class Customer {

    @Id
    private String id;

    private String firstName;
    private String lastName;

    @Indexed(unique = true)
    private String email;

    private String phoneNumber;
    private String dateOfBirth;

    @Indexed(unique = true, sparse = true)
    private String taxIdentifier;

    private Address address;
    private CustomerStatus status;
    private Instant createdAt;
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
        this.email=email == null ? null : email.trim().toLowerCase();
        this.phoneNumber=phoneNumber;
        this.dateOfBirth=dateOfBirth;
        this.taxIdentifier=taxIdentifier;
        this.address = address;
        this.updatedAt=Instant.now();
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

}
