package com.autolos.application.repository;

import com.autolos.application.domain.ApplicationDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ApplicationRepository extends MongoRepository<ApplicationDocument, String> {

}
