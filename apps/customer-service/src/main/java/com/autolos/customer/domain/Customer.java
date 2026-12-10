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
    private String addressLine1;
    private String addressLine2;
    private String city;
    private String state;
    private String postalCode;
    private String country;
    private CustomerStatus status;
    private Instant createdAt;
    private Instant updatedAt;

    public Customer() {}
    public void update(String firstName, String lastName, String email, String phoneNumber, String dateOfBirth,
            String taxIdentifier, String addressLine1, String addressLine2, String city, String state, String postalCode, String country) {
        this.firstName=firstName; this.lastName=lastName; this.email=email == null ? null : email.trim().toLowerCase();
        this.phoneNumber=phoneNumber; this.dateOfBirth=dateOfBirth; this.taxIdentifier=taxIdentifier;
        this.addressLine1=addressLine1; this.addressLine2=addressLine2; this.city=city; this.state=state;
        this.postalCode=postalCode; this.country=country; this.updatedAt=Instant.now();
    }
    public void initialize() { this.status=CustomerStatus.ACTIVE; this.createdAt=Instant.now(); this.updatedAt=this.createdAt; }
    public void deactivate() { this.status=CustomerStatus.INACTIVE; this.updatedAt=Instant.now(); }
    public String getId(){return id;} public String getFirstName(){return firstName;} public String getLastName(){return lastName;}
    public String getEmail(){return email;} public String getPhoneNumber(){return phoneNumber;} public String getDateOfBirth(){return dateOfBirth;}
    public String getTaxIdentifier(){return taxIdentifier;} public String getAddressLine1(){return addressLine1;} public String getAddressLine2(){return addressLine2;}
    public String getCity(){return city;} public String getState(){return state;} public String getPostalCode(){return postalCode;} public String getCountry(){return country;}
    public CustomerStatus getStatus(){return status;} public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
