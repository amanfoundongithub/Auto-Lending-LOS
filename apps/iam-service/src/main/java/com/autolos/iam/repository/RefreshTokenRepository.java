package com.autolos.iam.repository;

import com.autolos.iam.domain.RefreshTokenDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface RefreshTokenRepository extends MongoRepository<RefreshTokenDocument, String> {
    Optional<RefreshTokenDocument> findByTokenHash(String tokenHash);
    List<RefreshTokenDocument> findAllByUserIdAndRevokedFalse(String userId);
}
