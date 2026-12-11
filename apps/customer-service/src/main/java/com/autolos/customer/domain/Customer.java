package com.autolos.customer.domain;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("customers")
public class Customer {
    @Id private String id;
    private String firstName;
    private String lastName;
    @Indexed(unique = true) private String email;
    private String phoneNumber;
    private String dateOfBirth;
    @Indexed(unique = true, sparse = true) private String taxIdentifier;
    private Address address;
    private CustomerStatus status;
    private Instant createdAt;
    private Instant updatedAt;

    public Customer() {
        // Empty constructor
    }

    public void update(String firstName, String lastName, String email, String phoneNumber, String dateOfBirth,
            String taxIdentifier, Address address) {
        this.firstName=firstName; this.lastName=lastName; this.email=email == null ? null : email.trim().toLowerCase();
        this.phoneNumber=phoneNumber; this.dateOfBirth=dateOfBirth; this.taxIdentifier=taxIdentifier;
        this.address = address;
        this.updatedAt=Instant.now();
    }
    public void initialize() { this.status=CustomerStatus.ACTIVE; this.createdAt=Instant.now(); this.updatedAt=this.createdAt; }
    public void deactivate() { this.status=CustomerStatus.INACTIVE; this.updatedAt=Instant.now(); }
    public String getId(){return id;} public String getFirstName(){return firstName;} public String getLastName(){return lastName;}
    public String getEmail(){return email;} public String getPhoneNumber(){return phoneNumber;} public String getDateOfBirth(){return dateOfBirth;}
    public String getTaxIdentifier(){return taxIdentifier;}
    public CustomerStatus getStatus(){return status;} public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
    public Address getAddress() {
        return address;
    }
    public void setAddress(Address address) {
        this.address = address;
    }
}
