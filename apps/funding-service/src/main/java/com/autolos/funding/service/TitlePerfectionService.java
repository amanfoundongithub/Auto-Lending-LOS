package com.autolos.funding.service;

import com.autolos.contracts.dto.DmvEltNotificationDto;
import com.autolos.contracts.dto.TitleDefectCureRequest;
import com.autolos.contracts.dto.TitleSlaSweepReport;
import com.autolos.contracts.enums.TitlePerfectionStatus;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.events.TitleSlaBreachedPayload;
import com.autolos.funding.domain.VehicleTitleRecord;
import com.autolos.funding.domain.VehicleTitleRecord.DefectEventLog;
import com.autolos.funding.repository.VehicleTitleRepository;
import com.autolos.messaging.EventPublisher;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class TitlePerfectionService {

    private static final Logger log = LoggerFactory.getLogger(TitlePerfectionService.class);

    private final VehicleTitleRepository repository;
    private final EventPublisher eventPublisher;

    public TitlePerfectionService(VehicleTitleRepository repository, EventPublisher eventPublisher) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }

    public VehicleTitleRecord registerFundedLoanTitle(
            String loanId,
            String dealerId,
            String vin,
            String stateCode,
            LocalDate fundedDate,
            java.math.BigDecimal loanAmount) {

        return repository.findByLoanId(loanId).orElseGet(() -> {
            VehicleTitleRecord record = new VehicleTitleRecord(
                    loanId,
                    dealerId,
                    vin,
                    stateCode,
                    fundedDate,
                    loanAmount
            );
            log.info("[TITLE TRACKING INITIALIZED] LoanId='{}', VIN='{}', 30d-SLA='{}', 60d-Buyback='{}'",
                    loanId, vin, record.getPerfectionDeadline(), record.getBuybackRecourseDeadline());
            return repository.save(record);
        });
    }

    public VehicleTitleRecord processInboundElt(DmvEltNotificationDto notification) {
        VehicleTitleRecord record = repository.findByLoanId(notification.loanId())
                .orElseThrow(() -> new IllegalArgumentException("Title record not found for loan: " + notification.loanId()));

        if (record.getStatus() == TitlePerfectionStatus.PERFECTED) {
            log.warn("[DMV ELT DUPLICATE] LoanId='{}' is already PERFECTED", record.getLoanId());
            return record;
        }

        if (notification.approved()) {
            // Validation: Must be recorded as 1st lienholder
            if (notification.lienSequenceNumber() != null && notification.lienSequenceNumber() != 1) {
                record.setStatus(TitlePerfectionStatus.DEFECT);
                record.setCurrentDefectType(com.autolos.contracts.enums.TitleDefectType.LIENHOLDER_CODE_INCORRECT);
                record.setCurrentDefectNotes("DMV recorded lien with sequence #" + notification.lienSequenceNumber() + " instead of 1st lien.");
                log.error("[TITLE PERFECTION FAILED - NOT 1ST LIEN] LoanId='{}', Sequence={}", record.getLoanId(), notification.lienSequenceNumber());
            } else {
                record.setStatus(TitlePerfectionStatus.PERFECTED);
                record.setStateTitleNumber(notification.stateTitleNumber());
                record.setEltLienholderCode(notification.eltLienholderCode());
                record.setLienSequenceNumber(1);
                record.setLienRecordedDate(notification.transactionDate() != null ? notification.transactionDate() : LocalDate.now());
                record.setCurrentDefectType(null);
                record.setCurrentDefectNotes(null);
                log.info("[TITLE PERFECTED] LoanId='{}', TitleNo='{}', LienholderCode='{}'",
                        record.getLoanId(), record.getStateTitleNumber(), record.getEltLienholderCode());
            }
        } else {
            // DMV Rejection / Defect
            record.setStatus(TitlePerfectionStatus.DEFECT);
            record.setCurrentDefectType(notification.defectType());
            record.setCurrentDefectNotes(notification.defectNotes());

            record.getDefectHistory().add(new DefectEventLog(
                    notification.defectType(),
                    notification.defectNotes(),
                    Instant.now(),
                    null,
                    null
            ));

            log.warn("[TITLE DEFECT DETECTED] LoanId='{}', DefectType='{}', Notes='{}'",
                    record.getLoanId(), notification.defectType(), notification.defectNotes());
        }

        record.setUpdatedAt(Instant.now());
        return repository.save(record);
    }

    public VehicleTitleRecord cureDefect(TitleDefectCureRequest request) {
        VehicleTitleRecord record = repository.findByLoanId(request.loanId())
                .orElseThrow(() -> new IllegalArgumentException("Title record not found for loan: " + request.loanId()));

        if (record.getStatus() != TitlePerfectionStatus.DEFECT && record.getStatus() != TitlePerfectionStatus.OVERDUE) {
            throw new IllegalStateException("Cannot cure title in status: " + record.getStatus());
        }

        if (!record.getDefectHistory().isEmpty()) {
            DefectEventLog lastDefect = record.getDefectHistory().get(record.getDefectHistory().size() - 1);
            DefectEventLog curedLog = new DefectEventLog(
                    lastDefect.type(),
                    lastDefect.notes(),
                    lastDefect.loggedAt(),
                    request.curedByOperator() + " (Resubmission: " + request.resubmissionTrackingNumber() + ")",
                    Instant.now()
            );
            record.getDefectHistory().set(record.getDefectHistory().size() - 1, curedLog);
        }

        // Return to PENDING with reset defect indicators
        record.setStatus(TitlePerfectionStatus.PENDING);
        record.setCurrentDefectType(null);
        record.setCurrentDefectNotes("Cured: " + request.notes());
        record.setUpdatedAt(Instant.now());

        log.info("[TITLE DEFECT CURED] LoanId='{}' -> Transited back to PENDING. Resubmission='{}'",
                record.getLoanId(), request.resubmissionTrackingNumber());

        return repository.save(record);
    }

    public TitleSlaSweepReport runSlaEvaluationSweep() {
        LocalDate today = LocalDate.now();
        List<String> overdueList = new ArrayList<>();
        List<String> buybackList = new ArrayList<>();

        // 1. Check for titles exceeding 30-day perfection SLA
        List<VehicleTitleRecord> pendingOverdue = repository.findByStatusInAndPerfectionDeadlineBefore(
                List.of(TitlePerfectionStatus.PENDING, TitlePerfectionStatus.DEFECT),
                today
        );

        for (VehicleTitleRecord title : pendingOverdue) {
            title.setStatus(TitlePerfectionStatus.OVERDUE);
            title.setUpdatedAt(Instant.now());
            repository.save(title);
            Instant breachedAt = Instant.now();
            eventPublisher.publish(DomainEvent.of(
                    "funding.title.sla.breached",
                    title.getDealerId(),
                    null,
                    new TitleSlaBreachedPayload(title.getLoanId(), title.getDealerId(), title.getVin(), breachedAt)
            ));
            overdueList.add(title.getLoanId());
            log.warn("[TITLE SLA BREACH - OVERDUE] LoanId='{}', DealerId='{}', Deadline was '{}'",
                    title.getLoanId(), title.getDealerId(), title.getPerfectionDeadline());
        }

        // 2. Check for overdue titles exceeding 60-day buyback recourse SLA
        List<VehicleTitleRecord> recourseViolations = repository.findByStatusAndBuybackRecourseDeadlineBefore(
                TitlePerfectionStatus.OVERDUE,
                today
        );

        for (VehicleTitleRecord title : recourseViolations) {
            title.setStatus(TitlePerfectionStatus.BUYBACK_DEMANDED);
            title.setBuybackDemandNoticeId("DEMAND-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            title.setBuybackDemandedAt(Instant.now());
            title.setUpdatedAt(Instant.now());
            repository.save(title);
            buybackList.add(title.getLoanId());

            log.error("[MANDATORY DEALER BUYBACK TRIGGERED] LoanId='{}', DealerId='{}', Notice='{}', Balance='${}'",
                    title.getLoanId(), title.getDealerId(), title.getBuybackDemandNoticeId(), title.getOutstandingLoanBalance());
        }

        int totalEvaluated = pendingOverdue.size() + recourseViolations.size();
        return new TitleSlaSweepReport(
                totalEvaluated,
                overdueList.size(),
                buybackList.size(),
                overdueList,
                buybackList
        );
    }

    public VehicleTitleRecord getTitleStatus(String loanId) {
        return repository.findByLoanId(loanId)
                .orElseThrow(() -> new IllegalArgumentException("Title record not found for loan: " + loanId));
    }
}
