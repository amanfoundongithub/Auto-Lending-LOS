package com.autolos.iam.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "signing_magic_links")
public class SigningMagicLinkDocument {

    @Id
    private String magicLinkId;

    @Indexed(unique = true)
    private String tokenHash;

    @Indexed
    private String applicationId;
    private String customerId;
    private String applicantRole;
    private String recipientEmail;

    @Indexed(expireAfter = "0s")
    private Instant expiresAt;
    private Instant redeemedAt;
    private boolean revoked;
}
