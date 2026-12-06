package com.autolos.document.repository;

import com.autolos.document.domain.DocumentMetadata;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DocumentRepository extends MongoRepository<DocumentMetadata, String> {

    /**
     * Find a document by its public business identifier (e.g., DOC-4D4B4343, AAN-3A81BF20).
     */
    Optional<DocumentMetadata> findByDocumentId(String documentId);

    /**
     * Find all documents associated with a loan application (stipulations, contracts, notices).
     */
    List<DocumentMetadata> findByApplicationId(String applicationId);

    /**
     * Find documents of a specific type for an application (e.g., finding all PROOF_OF_FULL_COVERAGE_INSURANCE uploads).
     */
    List<DocumentMetadata> findByApplicationIdAndDocumentType(String applicationId, String documentType);

    /**
     * Check if a document already exists by its public ID.
     */
    boolean existsByDocumentId(String documentId);
}