package com.autolos.customer.service.impl;

import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.dto.CustomerExposureResponse;
import com.autolos.contracts.dto.LinkRelationshipsRequest;
import com.autolos.contracts.enums.CustomerRelationshipType;
import com.autolos.contracts.events.CustomerExposureUpdatedPayload;
import com.autolos.contracts.events.CustomerMergedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.customer.domain.Customer;
import com.autolos.customer.domain.CustomerStatus;
import com.autolos.customer.domain.Relationship;
import com.autolos.customer.mapper.CustomerMapper;
import com.autolos.customer.model.CustomerRequest;
import com.autolos.customer.model.MergeCustomersRequest;
import com.autolos.customer.repository.CustomerRepository;
import com.autolos.customer.service.CustomerService;
import com.autolos.messaging.EventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.math.BigDecimal;
import java.util.*;

@Service
@Slf4j
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerMapper customerMapper;
    private final EventPublisher eventPublisher;

    @Override
    public Customer resolveOrGet(ApplicantDto applicantDetails) {
        if (applicantDetails == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Applicant details are required");
        }
        if (!hasText(applicantDetails.firstName())
            || !hasText(applicantDetails.lastName())
            || applicantDetails.dateOfBirth() == null
            || !hasText(applicantDetails.taxId())
            || !hasText(applicantDetails.email())
            || !hasText(applicantDetails.phoneNumber())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Name, date of birth, tax identifier, email, and phone number are required to resolve a customer");
        }

        String taxIdentifier = normalizeTaxIdentifier(applicantDetails.taxId());
        if (!hasText(taxIdentifier)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tax identifier is invalid");
        }
        String normalizedLastName = normalizeName(applicantDetails.lastName());
        String mobileNumber = normalizeMobile(applicantDetails.phoneNumber());
        Customer customer;

        if (hasText(applicantDetails.customerId())) {
            customer = customerRepository.findById(applicantDetails.customerId().trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "No customer found with the supplied customer ID"));
            ensureResolvable(customer);
            String existingTaxIdentifier = normalizeTaxIdentifier(customer.getTaxIdentifier());
            if (existingTaxIdentifier != null && !existingTaxIdentifier.equals(taxIdentifier)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The customer ID is associated with a different tax identifier");
            }
            if (existingTaxIdentifier == null) {
                customer.setTaxIdentifier(taxIdentifier);
            }
        } else {
            customer = customerRepository.findByTaxIdentifierIgnoreCase(taxIdentifier)
                .or(() -> customerRepository.findByTaxIdentifierIgnoreCase(applicantDetails.taxId().trim()))
                .orElseGet(() -> findFuzzyMatch(mobileNumber,
                    applicantDetails.dateOfBirth().toString(), normalizedLastName));

            if (customer == null) {
                CustomerRequest request = new CustomerRequest(
                    applicantDetails.firstName().trim(),
                    applicantDetails.lastName().trim(),
                    normalizeEmail(applicantDetails.email()),
                    mobileNumber,
                    applicantDetails.dateOfBirth(),
                    taxIdentifier,
                    null
                );
                Customer newCustomer = customerMapper.toCustomer(request);
                newCustomer.initialize();
                recordApplication(newCustomer, applicantDetails.applicationId());
                try {
                    return customerRepository.save(newCustomer);
                } catch (DuplicateKeyException duplicateTaxIdentifier) {
                    Customer concurrentlyCreated = customerRepository.findByTaxIdentifierIgnoreCase(taxIdentifier)
                        .or(() -> customerRepository.findByTaxIdentifierIgnoreCase(applicantDetails.taxId().trim()))
                        .orElseThrow(() -> duplicateTaxIdentifier);
                    ensureResolvable(concurrentlyCreated);
                    updateContactInfo(concurrentlyCreated, applicantDetails, mobileNumber);
                    recordApplication(concurrentlyCreated, applicantDetails.applicationId());
                    return customerRepository.save(concurrentlyCreated);
                }
            }

            ensureResolvable(customer);
            String existingTaxIdentifier = normalizeTaxIdentifier(customer.getTaxIdentifier());
            if (existingTaxIdentifier != null && !existingTaxIdentifier.equals(taxIdentifier)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The applicant details match a customer with a different tax identifier");
            }
            if (existingTaxIdentifier == null) {
                customer.setTaxIdentifier(taxIdentifier);
            }
        }

        updateContactInfo(customer, applicantDetails, mobileNumber);
        recordApplication(customer, applicantDetails.applicationId());
        return customerRepository.save(customer);
    }

    @Override
    public void linkHouseholdRelationships(LinkRelationshipsRequest request) {
        if (request == null || !hasText(request.primaryCustomerId()) || !hasText(request.applicationId())
            || request.coApplicants() == null || request.coApplicants().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Primary customer, application ID, and co-applicants are required");
        }

        Customer primary = customerRepository.findById(request.primaryCustomerId().trim())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Primary customer not found"));
        ensureResolvable(primary);

        Map<String, LinkRelationshipsRequest.LinkEntry> uniqueEntries = new LinkedHashMap<>();
        for (LinkRelationshipsRequest.LinkEntry entry : request.coApplicants()) {
            if (entry == null || !hasText(entry.coCustomerId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Co-applicant customer ID is required");
            }
            String coCustomerId = entry.coCustomerId().trim();
            if (!coCustomerId.equals(primary.getId())) {
                uniqueEntries.put(coCustomerId, entry);
            }
        }

        Instant now = Instant.now();
        List<Customer> coCustomers = new ArrayList<>();
        for (Map.Entry<String, LinkRelationshipsRequest.LinkEntry> item : uniqueEntries.entrySet()) {
            Customer coApplicant = customerRepository.findById(item.getKey())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Co-applicant not found: " + item.getKey()));
            ensureResolvable(coApplicant);

            CustomerRelationshipType type = item.getValue().relationshipType();
            if (type == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Relationship type is required for co-applicant " + item.getKey());
            }

            primary.upsertRelationship(new Relationship(
                coApplicant.getId(), type, request.applicationId(), true, now));
            coApplicant.upsertRelationship(new Relationship(
                primary.getId(), inverseOf(type), request.applicationId(), true, now));
            coApplicant.setUpdatedAt(now);
            coCustomers.add(coApplicant);
        }

        primary.setUpdatedAt(now);
        customerRepository.saveAll(coCustomers);
        customerRepository.save(primary);
    }

    private CustomerRelationshipType inverseOf(CustomerRelationshipType type) {
        return switch (type) {
            case PARENT -> CustomerRelationshipType.CHILD;
            case CHILD -> CustomerRelationshipType.PARENT;
            case SPOUSE, SIBLING, CO_SIGNER, GUARANTOR, OTHER -> type;
        };
    }

    @Override
    public CustomerExposureResponse getExposure(String customerId) {
        Customer primary = getById(customerId);
        Set<String> directLoanIds = primary.getActiveLoanIds() == null
            ? Set.of() : primary.getActiveLoanIds();
        BigDecimal directExposure = nonNegativeOrZero(primary.getTotalActiveExposure());

        Set<String> householdMemberIds = primary.getRelationships() == null
            ? Set.of()
            : primary.getRelationships().stream()
                .filter(Objects::nonNull)
                .filter(this::isActiveHouseholdEdge)
                .map(Relationship::getRelatedToCustomerId)
                .filter(id -> hasText(id) && !id.equals(primary.getId()))
                .collect(java.util.stream.Collectors.toSet());

        BigDecimal linkedExposure = BigDecimal.ZERO;
        Set<String> linkedLoanIds = new HashSet<>();
        boolean linkedSanctioned = false;
        if (!householdMemberIds.isEmpty()) {
            for (Customer member : customerRepository.findAllById(householdMemberIds)) {
                if (member == null) continue;
                linkedExposure = linkedExposure.add(nonNegativeOrZero(member.getTotalActiveExposure()));
                if (member.getActiveLoanIds() != null) {
                    linkedLoanIds.addAll(member.getActiveLoanIds());
                }
                linkedSanctioned |= member.getStatus() == CustomerStatus.FLAGGED_SANCTIONS
                    || "CONFIRMED_HIT".equalsIgnoreCase(member.getOfacSanctionsStatus());
            }
        }

        String kycStatus = hasText(primary.getIdentityVerificationStatus())
            ? primary.getIdentityVerificationStatus()
            : primary.isIdentityVerified() ? "VERIFIED" : "PENDING";
        String sanctionsStatus = primary.getStatus() == CustomerStatus.FLAGGED_SANCTIONS
            ? "CONFIRMED_HIT"
            : hasText(primary.getOfacSanctionsStatus()) ? primary.getOfacSanctionsStatus() : "PENDING";

        return new CustomerExposureResponse(
            primary.getId(),
            primary.getStatus() == null ? "UNKNOWN" : primary.getStatus().name(),
            kycStatus,
            sanctionsStatus,
            linkedSanctioned,
            directLoanIds.size(),
            directExposure,
            linkedLoanIds.size(),
            linkedExposure,
            directExposure.add(linkedExposure)
        );
    }

    @Override
    public void applyExposureSnapshot(String eventId, CustomerExposureUpdatedPayload payload) {
        if (payload == null || !hasText(payload.customerId())) return;
        Customer customer = customerRepository.findById(payload.customerId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Customer not found for exposure update"));
        if (hasText(eventId) && customer.getProcessedExposureEventIds() != null
            && customer.getProcessedExposureEventIds().contains(eventId)) {
            return;
        }
        if (payload.snapshotAt() != null && customer.getExposureUpdatedAt() != null
            && payload.snapshotAt().isBefore(customer.getExposureUpdatedAt())) {
            return;
        }

        customer.setActiveLoanIds(payload.activeLoanIds() == null
            ? new HashSet<>() : new HashSet<>(payload.activeLoanIds()));
        customer.setTotalActiveExposure(nonNegativeOrZero(payload.totalActiveExposure()));
        customer.setExposureUpdatedAt(payload.snapshotAt() == null ? Instant.now() : payload.snapshotAt());
        if (hasText(eventId)) {
            if (customer.getProcessedExposureEventIds() == null) {
                customer.setProcessedExposureEventIds(new HashSet<>());
            }
            customer.getProcessedExposureEventIds().add(eventId);
        }
        customerRepository.save(customer);
    }

    @Override
    public Customer mergeCustomers(MergeCustomersRequest request) {
        if (request == null || !hasText(request.survivingCustomerId())
            || !hasText(request.duplicateCustomerId()) || !hasText(request.auditReason())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Survivor ID, duplicate ID, and audit reason are required");
        }
        String survivorId = request.survivingCustomerId().trim();
        String duplicateId = request.duplicateCustomerId().trim();
        if (survivorId.equals(duplicateId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Cannot merge a customer profile into itself");
        }

        Customer survivor = customerRepository.findById(survivorId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Surviving customer not found"));
        Customer duplicate = customerRepository.findById(duplicateId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Duplicate customer not found"));

        if (survivor.getStatus() == CustomerStatus.MERGED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "The surviving profile is already merged; select its current survivor");
        }
        if (duplicate.getStatus() == CustomerStatus.MERGED) {
            if (!survivorId.equals(duplicate.getMergedIntoCustomerId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Duplicate customer is already merged into another profile");
            }
            String recordedReason = hasText(duplicate.getMergeAuditReason())
                ? duplicate.getMergeAuditReason() : request.auditReason().trim();
            repairRelationshipReferences(duplicateId, survivorId);
            publishCustomerMerged(survivor, duplicate, recordedReason,
                duplicate.getMergedAt() == null ? Instant.now() : duplicate.getMergedAt());
            return survivor;
        }

        String survivorTax = normalizeTaxIdentifier(survivor.getTaxIdentifier());
        String duplicateTax = normalizeTaxIdentifier(duplicate.getTaxIdentifier());
        if (survivorTax != null && duplicateTax != null && !survivorTax.equals(duplicateTax)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Profiles have different tax identifiers; they cannot be merged automatically");
        }

        Instant mergedAt = Instant.now();
        mergeCustomerData(survivor, duplicate);
        if (survivorTax == null && duplicateTax != null) {
            survivor.setTaxIdentifier(duplicate.getTaxIdentifier());
        }

        String duplicateOriginalTax = duplicate.getTaxIdentifier();
        CustomerStatus duplicateOriginalStatus = duplicate.getStatus();
        String duplicateOriginalTarget = duplicate.getMergedIntoCustomerId();
        Instant duplicateOriginalMergedAt = duplicate.getMergedAt();
        String duplicateOriginalReason = duplicate.getMergeAuditReason();
        Set<String> duplicateOriginalLoanIds = duplicate.getActiveLoanIds() == null
            ? new HashSet<>() : new HashSet<>(duplicate.getActiveLoanIds());
        BigDecimal duplicateOriginalExposure = duplicate.getTotalActiveExposure();
        Instant duplicateOriginalExposureUpdatedAt = duplicate.getExposureUpdatedAt();
        Instant duplicateOriginalUpdatedAt = duplicate.getUpdatedAt();

        duplicate.setTaxIdentifier(null);
        duplicate.setStatus(CustomerStatus.MERGED);
        duplicate.setMergedIntoCustomerId(survivorId);
        duplicate.setMergedAt(mergedAt);
        duplicate.setMergeAuditReason(request.auditReason().trim());
        duplicate.setActiveLoanIds(new HashSet<>());
        duplicate.setTotalActiveExposure(BigDecimal.ZERO);
        duplicate.setExposureUpdatedAt(mergedAt);
        duplicate.setUpdatedAt(mergedAt);
        survivor.setUpdatedAt(mergedAt);

        customerRepository.save(duplicate);
        try {
            customerRepository.save(survivor);
        } catch (RuntimeException saveFailure) {
            duplicate.setTaxIdentifier(duplicateOriginalTax);
            duplicate.setStatus(duplicateOriginalStatus);
            duplicate.setMergedIntoCustomerId(duplicateOriginalTarget);
            duplicate.setMergedAt(duplicateOriginalMergedAt);
            duplicate.setMergeAuditReason(duplicateOriginalReason);
            duplicate.setActiveLoanIds(duplicateOriginalLoanIds);
            duplicate.setTotalActiveExposure(duplicateOriginalExposure);
            duplicate.setExposureUpdatedAt(duplicateOriginalExposureUpdatedAt);
            duplicate.setUpdatedAt(duplicateOriginalUpdatedAt);
            duplicateRepositoryRestore(duplicate, saveFailure);
            throw saveFailure;
        }

        repairRelationshipReferences(duplicateId, survivorId);
        publishCustomerMerged(survivor, duplicate, request.auditReason().trim(), mergedAt);
        return survivor;
    }

    private void repairRelationshipReferences(String duplicateId, String survivorId) {
        for (Customer customer : customerRepository.findByRelationshipToCustomerId(duplicateId)) {
            if (customer.getId().equals(duplicateId) || customer.getId().equals(survivorId)
                || customer.getRelationships() == null) {
                continue;
            }
            List<Relationship> duplicateEdges = customer.getRelationships().stream()
                .filter(Objects::nonNull)
                .filter(edge -> duplicateId.equals(edge.getRelatedToCustomerId()))
                .toList();
            for (Relationship edge : duplicateEdges) {
                customer.upsertRelationship(new Relationship(
                    survivorId, edge.getRelationshipType(), edge.getApplicationId(),
                    edge.isActive(), edge.getLinkedAt()));
            }
            if (!duplicateEdges.isEmpty()) {
                customer.setUpdatedAt(Instant.now());
                customerRepository.save(customer);
            }
        }
    }

    private void mergeCustomerData(Customer survivor, Customer duplicate) {
        if (!hasText(survivor.getFirstName())) survivor.setFirstName(duplicate.getFirstName());
        if (!hasText(survivor.getLastName())) survivor.setLastName(duplicate.getLastName());
        if (!hasText(survivor.getNormalizedLastName())) {
            survivor.setNormalizedLastName(duplicate.getNormalizedLastName() != null
                ? duplicate.getNormalizedLastName() : normalizeName(duplicate.getLastName()));
        }
        if (!hasText(survivor.getDateOfBirth())) survivor.setDateOfBirth(duplicate.getDateOfBirth());
        if (survivor.getEmail() == null) survivor.setEmail(new ArrayList<>());
        if (duplicate.getEmail() != null) {
            duplicate.getEmail().stream().filter(Objects::nonNull)
                .filter(email -> survivor.getEmail().stream().noneMatch(email::equalsIgnoreCase))
                .forEach(survivor.getEmail()::add);
        }
        if (survivor.getPhoneNumber() == null) survivor.setPhoneNumber(new ArrayList<>());
        if (duplicate.getPhoneNumber() != null) {
            duplicate.getPhoneNumber().stream().filter(Objects::nonNull)
                .filter(phone -> !survivor.getPhoneNumber().contains(phone))
                .forEach(survivor.getPhoneNumber()::add);
        }

        if (survivor.getAddress() == null) survivor.setAddress(new ArrayList<>());
        if (duplicate.getAddress() != null) {
            duplicate.getAddress().stream().filter(Objects::nonNull)
                .filter(address -> !survivor.getAddress().contains(address))
                .forEach(survivor.getAddress()::add);
        }
        if (survivor.getPreviousAddresses() == null) survivor.setPreviousAddresses(new ArrayList<>());
        if (duplicate.getPreviousAddresses() != null) {
            duplicate.getPreviousAddresses().stream().filter(Objects::nonNull)
                .filter(address -> !survivor.getPreviousAddresses().contains(address))
                .forEach(survivor.getPreviousAddresses()::add);
        }
        if (survivor.getVerificationDetails() == null) survivor.setVerificationDetails(new ArrayList<>());
        if (duplicate.getVerificationDetails() != null) {
            survivor.getVerificationDetails().addAll(duplicate.getVerificationDetails());
        }
        if (survivor.getRelationships() == null) survivor.setRelationships(new ArrayList<>());
        survivor.mergeRelationshipsFrom(duplicate.getRelationships(), duplicate.getId());

        if (survivor.getApplicationIds() == null) survivor.setApplicationIds(new HashSet<>());
        if (duplicate.getApplicationIds() != null) survivor.getApplicationIds().addAll(duplicate.getApplicationIds());
        if (survivor.getActiveLoanIds() == null) survivor.setActiveLoanIds(new HashSet<>());
        if (duplicate.getActiveLoanIds() != null) survivor.getActiveLoanIds().addAll(duplicate.getActiveLoanIds());
        survivor.setTotalActiveExposure(nonNegativeOrZero(survivor.getTotalActiveExposure())
            .add(nonNegativeOrZero(duplicate.getTotalActiveExposure())));
        if (!survivor.isIdentityVerified() && duplicate.isIdentityVerified()) {
            survivor.setIdentityVerified(true);
            survivor.setIdentityVerificationStatus("VERIFIED");
        }
        if (duplicate.getStatus() == CustomerStatus.FLAGGED_SANCTIONS
            || "CONFIRMED_HIT".equalsIgnoreCase(duplicate.getOfacSanctionsStatus())) {
            survivor.setStatus(CustomerStatus.FLAGGED_SANCTIONS);
            survivor.setOfacSanctionsStatus("CONFIRMED_HIT");
        }
    }

    private void publishCustomerMerged(Customer survivor, Customer duplicate, String auditReason, Instant mergedAt) {
        CustomerMergedPayload payload = new CustomerMergedPayload(
            survivor.getId(), duplicate.getId(), auditReason,
            survivor.getApplicationIds() == null ? List.of() : new ArrayList<>(survivor.getApplicationIds()),
            mergedAt);
        eventPublisher.publish(DomainEvent.of("CUSTOMER_MERGED", duplicate.getId(), null, payload));
    }

    private void duplicateRepositoryRestore(Customer duplicate, RuntimeException originalFailure) {
        try {
            customerRepository.save(duplicate);
        } catch (RuntimeException restoreFailure) {
            originalFailure.addSuppressed(restoreFailure);
        }
    }

    private boolean isActiveHouseholdEdge(Relationship relationship) {
        boolean active = relationship.isActive() || relationship.getApplicationId() == null;
        CustomerRelationshipType type = relationship.getRelationshipType();
        return active && (type == CustomerRelationshipType.SPOUSE
            || type == CustomerRelationshipType.CO_SIGNER
            || type == CustomerRelationshipType.GUARANTOR);
    }

    private static BigDecimal nonNegativeOrZero(BigDecimal value) {
        return value == null || value.signum() < 0 ? BigDecimal.ZERO : value;
    }

    private Customer findFuzzyMatch(String mobileNumber, String dateOfBirth, String normalizedLastName) {
        List<Customer> candidates = customerRepository.findCandidatesByPhoneAndDateOfBirth(mobileNumber, dateOfBirth)
            .stream()
            .filter(candidate -> normalizedLastName.equals(
                candidate.getNormalizedLastName() == null
                    ? normalizeName(candidate.getLastName())
                    : normalizeName(candidate.getNormalizedLastName())))
            .toList();

        if (candidates.size() > 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Applicant details match multiple customer profiles; manual resolution is required");
        }
        return candidates.isEmpty() ? null : candidates.get(0);
    }

    private void updateContactInfo(Customer customer, ApplicantDto applicantDetails, String mobileNumber) {
        if (customer.getEmail() == null) customer.setEmail(new ArrayList<>());
        if (customer.getPhoneNumber() == null) customer.setPhoneNumber(new ArrayList<>());

        String email = normalizeEmail(applicantDetails.email());
        if (customer.getEmail().stream().noneMatch(existing -> email.equalsIgnoreCase(existing))) {
            customer.getEmail().add(email);
        }

        if (customer.getPhoneNumber().stream().noneMatch(existing -> mobileNumber.equals(existing))) {
            customer.getPhoneNumber().add(mobileNumber);
        }

        if (!hasText(customer.getFirstName())) customer.setFirstName(applicantDetails.firstName().trim());
        if (!hasText(customer.getLastName())) customer.setLastName(applicantDetails.lastName().trim());
        if (!hasText(customer.getNormalizedLastName())) {
            customer.setNormalizedLastName(normalizeName(customer.getLastName()));
        }
        if (!hasText(customer.getDateOfBirth())) customer.setDateOfBirth(applicantDetails.dateOfBirth().toString());
    }

    private void recordApplication(Customer customer, String applicationId) {
        if (!hasText(applicationId)) return;
        if (customer.getApplicationIds() == null) customer.setApplicationIds(new HashSet<>());
        customer.getApplicationIds().add(applicationId.trim());
    }

    private void ensureResolvable(Customer customer) {
        if (customer.getStatus() == CustomerStatus.MERGED) {
            String survivingId = hasText(customer.getMergedIntoCustomerId())
                ? " " + customer.getMergedIntoCustomerId()
                : "";
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Customer profile was merged; re-query the surviving record" + survivingId);
        }
        if (customer.getStatus() == CustomerStatus.INACTIVE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Inactive customer profiles cannot be resolved for a new application");
        }
    }

    private static String normalizeTaxIdentifier(String value) {
        if (!hasText(value)) return null;
        return value.trim().replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
    }

    private static String normalizeName(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
    }

    private static String normalizeMobile(String value) {
        return value == null ? null : value.trim();
    }

    private static String normalizeEmail(String value) {
        return value == null ? null : value.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }



    public Customer create(CustomerRequest request) {
        log.info("Received request to create new customer for email={} name={} {}.", request.email(), request.firstName(), request.lastName());
        try {
            ensureUnique(request);
        } catch (ResponseStatusException e) {
            log.warn("Error while creating customer: ", e);
            throw e;
        }
        return customerRepository.save(
            customerMapper.toCustomer(request)
        );
    }

    public Customer getById(String id) {
        return customerRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "The customer with the given Id could not be found!"));
    }

    public List<Customer> searchByQuery(String query) {
        if(query == null || query.isBlank() || query.length() < 2) {
            return new ArrayList<>();
        }
        return customerRepository.findByStatusAndFirstNameContainingIgnoreCaseOrStatusAndLastNameContainingIgnoreCaseOrStatusAndEmailContainingIgnoreCase(
            CustomerStatus.ACTIVE, query, CustomerStatus.ACTIVE, query, CustomerStatus.ACTIVE, query);
    }

    public Customer update(String id, CustomerRequest request) {
        Customer c = getById(id);
        try {
            ensureUnique(request);
        } catch (ResponseStatusException e) {
            log.warn("Error while updating customer: ", e);
            throw e;
        }
        return customerRepository.save(customerMapper.update(c, request));
    }

    public void deactivate(String id) {
        Customer c = getById(id);
        c.deactivate();
        customerRepository.save(c);
    }

    private void ensureUnique(@NonNull CustomerRequest r) {

        boolean existsByEmail = customerRepository.existsByEmailIgnoreCase(r.email());
        if(existsByEmail) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A customer with this email already exists!");
        }

        boolean existsByTaxIdentifier = customerRepository.existsByTaxIdentifier(r.taxIdentifier());
        if(existsByTaxIdentifier) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A customer with this tax identifier already exists!");
        }

    }
}
