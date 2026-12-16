package com.autolos.iam.repository;

import com.autolos.iam.domain.SigningMagicLinkDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface SigningMagicLinkRepository extends MongoRepository<SigningMagicLinkDocument, String> {
    Optional<SigningMagicLinkDocument> findByTokenHash(String tokenHash);
}
