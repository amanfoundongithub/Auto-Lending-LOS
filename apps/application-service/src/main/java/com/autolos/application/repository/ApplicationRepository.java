package com.autolos.application.repository;

import com.autolos.application.domain.ApplicationDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface ApplicationRepository extends MongoRepository<ApplicationDocument, String> {
    Optional<ApplicationDocument> findByIdempotencyKey(String idempotencyKey);
}
