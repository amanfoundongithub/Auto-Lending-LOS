package com.autolos.dealer.repository;

import com.autolos.dealer.domain.DealerDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface DealerRepository extends MongoRepository<DealerDocument, String> {
    boolean existsByTaxIdOrLicenseNumber(String taxId, String licenseNumber);
}
