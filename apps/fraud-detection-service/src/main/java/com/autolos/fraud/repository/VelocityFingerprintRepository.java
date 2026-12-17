package com.autolos.fraud.repository;

import com.autolos.fraud.domain.VelocityFingerprintDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;

public interface VelocityFingerprintRepository extends MongoRepository<VelocityFingerprintDocument, String> {
    List<VelocityFingerprintDocument> findAllByAttributeTypeAndAttributeHashAndRecordedAtAfter(
        String attributeType,
        String attributeHash,
        Instant after
    );
}
