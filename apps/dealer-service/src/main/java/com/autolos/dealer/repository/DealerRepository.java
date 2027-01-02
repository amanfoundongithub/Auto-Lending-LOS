package com.autolos.dealer.repository;

import com.autolos.dealer.domain.DealerDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;

public interface DealerRepository extends MongoRepository<DealerDocument, String> {
    boolean existsByTaxIdOrLicenseNumber(String taxId, String licenseNumber);

    @Query("{ '$or': [ " +
        "  { '_id': ?0 }, " +
        "  { 'legalBusinessName': { '$regex': ?0, '$options': 'i' } }, " +
        "  { 'dbaName': { '$regex': ?0, '$options': 'i' } }, " +
        "  { 'taxId': { '$regex': ?0, '$options': 'i' } }, " +
        "  { 'licenseNumber': { '$regex': ?0, '$options': 'i' } } " +
        "] }")
    List<DealerDocument> searchDealers(String searchTerm);
}
