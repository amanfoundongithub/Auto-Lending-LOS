package com.autolos.iam.repository;

import com.autolos.iam.domain.UserAccountDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface UserAccountRepository extends MongoRepository<UserAccountDocument, String> {
    Optional<UserAccountDocument> findByEmailIgnoreCase(String email);
    boolean                       existsByEmailIgnoreCase(String email);
    List<UserAccountDocument>     findAllByDealerId(String dealerId);
}
