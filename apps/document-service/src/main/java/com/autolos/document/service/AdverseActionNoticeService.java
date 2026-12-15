package com.autolos.document.service;

import com.autolos.contracts.events.AdverseActionGeneratedPayload;
import com.autolos.contracts.events.ApplicationDeclinedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.document.domain.DocumentMetadata;
import com.autolos.document.repository.DocumentRepository;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

@Service
public class AdverseActionNoticeService {

    private static final Logger log = LoggerFactory.getLogger(AdverseActionNoticeService.class);

    private final DocumentRepository documentRepository;
    private final EventPublisher eventPublisher;

    public AdverseActionNoticeService(DocumentRepository documentRepository, EventPublisher eventPublisher) {
        this.documentRepository = documentRepository;
        this.eventPublisher = eventPublisher;
    }

    public void generateNotice(ApplicationDeclinedPayload payload) {
        String noticeId = "AAN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        log.info("[AAN GENERATION START] AppId='{}', NoticeId='{}'", payload.applicationId(), noticeId);

        // Limit to top 4 principal reasons per ECOA Regulation B
        List<String> principalReasons = (payload.adverseReasons() != null)
                ? payload.adverseReasons().stream().limit(4).toList()
                : List.of("Unfavorable debt or collateral evaluation");

        // Construct official ECOA & FCRA Disclosure text
        StringBuilder noticeText = new StringBuilder();
        noticeText.append("================================================================================\n");
        noticeText.append("                 STATEMENT OF CREDIT DENIAL, TERMINATION OR CHANGE              \n");
        noticeText.append("                      Auto-LOS Capital Lending Services, Inc.                   \n");
        noticeText.append("================================================================================\n\n");
        noticeText.append("Notice ID: ").append(noticeId).append("\n");
        noticeText.append("Date: ").append(Instant.now()).append("\n");
        noticeText.append("Applicant: ").append(payload.primaryApplicant().firstName()).append(" ")
                  .append(payload.primaryApplicant().lastName()).append("\n");
        if (payload.coApplicants() != null && !payload.coApplicants().isEmpty()) {
            noticeText.append("Co-applicant(s): ");
            noticeText.append(payload.coApplicants().stream()
                .map(applicant -> applicant.firstName() + " " + applicant.lastName())
                .collect(java.util.stream.Collectors.joining(", ")))
                .append("\n");
        }
        noticeText.append("Application Reference: ").append(payload.applicationId()).append("\n\n");

        noticeText.append("SECTION 1: PRINCIPAL REASON(S) FOR CREDIT ADVERSE ACTION\n");
        noticeText.append("--------------------------------------------------------------------------------\n");
        for (int i = 0; i < principalReasons.size(); i++) {
            noticeText.append(i + 1).append(". ").append(principalReasons.get(i)).append("\n");
        }
        noticeText.append("\n");

        noticeText.append("SECTION 2: DISCLOSURE OF CREDIT SCORE (FCRA § 615(a))\n");
        noticeText.append("--------------------------------------------------------------------------------\n");
        noticeText.append("Credit Reporting Agency: ").append(payload.creditBureauName()).append("\n");
        noticeText.append("Address: P.O. Box 4500, Allen, TX 75013 | Toll-free: 1-888-397-3742\n");
        noticeText.append("Credit Score Used: ").append(payload.primaryCreditScore() != null ? payload.primaryCreditScore() : "N/A").append(" (Score Range: 250 - 900)\n");
        noticeText.append("Date Pulled: ").append(payload.declinedAt()).append("\n\n");

        noticeText.append("SECTION 3: NOTICE OF YOUR RIGHT TO A FREE COPY OF YOUR CREDIT REPORT\n");
        noticeText.append("--------------------------------------------------------------------------------\n");
        noticeText.append("Under the Fair Credit Reporting Act, you have the right to obtain a free copy of\n");
        noticeText.append("your credit report from the consumer reporting agency identified above within 60 days\n");
        noticeText.append("of receiving this notice. The credit bureau played no part in our decision and is\n");
        noticeText.append("unable to supply specific reasons why credit was denied.\n\n");

        noticeText.append("SECTION 4: EQUAL CREDIT OPPORTUNITY ACT (ECOA) MANDATORY NOTICE\n");
        noticeText.append("--------------------------------------------------------------------------------\n");
        noticeText.append("The Federal Equal Credit Opportunity Act prohibits creditors from discriminating\n");
        noticeText.append("against credit applicants on the basis of race, color, religion, national origin,\n");
        noticeText.append("sex, marital status, age (provided the applicant has the capacity to contract),\n");
        noticeText.append("or because all or part of the applicant's income derives from public assistance.\n");

        // Save generated document metadata
        DocumentMetadata metadata = new DocumentMetadata();
        metadata.setDocumentId(noticeId);
        metadata.setApplicationId(payload.applicationId());
        metadata.setDocumentType("ADVERSE_ACTION_NOTICE");
        metadata.setFileName("Adverse_Action_Notice_" + payload.applicationId() + ".txt");
        metadata.setContentType("text/plain");
        metadata.setFileSizeBytes((long) noticeText.toString().getBytes(StandardCharsets.UTF_8).length);
        metadata.setCreatedAt(Instant.now());

        documentRepository.save(metadata);

        // Emit ADVERSE_ACTION_GENERATED event back to topic
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        AdverseActionGeneratedPayload eventPayload = new AdverseActionGeneratedPayload(
                payload.applicationId(),
                noticeId,
                "/api/v1/documents/" + noticeId + "/download",
                Instant.now()
        );

        DomainEvent<AdverseActionGeneratedPayload> event = DomainEvent.of(
                "ADVERSE_ACTION_GENERATED",
                payload.applicationId(),
                correlationId,
                eventPayload
        );
        eventPublisher.publish(event);

        log.info("[AAN GENERATED & STORED] NoticeId='{}', AppId='{}'", noticeId, payload.applicationId());
    }
}
