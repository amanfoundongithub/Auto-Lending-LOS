package com.autolos.document.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.events.AdverseActionGeneratedPayload;
import com.autolos.contracts.events.ApplicationDeclinedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.document.controller.DocumentController;
import com.autolos.document.domain.DocumentMetadata;
import com.autolos.document.repository.DocumentRepository;
import com.autolos.document.storage.LocalStorageAdapter;
import com.autolos.document.storage.StorageService;
import com.autolos.messaging.EventPublisher;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class AdverseActionNoticeServiceTest {
    @TempDir
    Path storageDirectory;

    @Test
    void storesRetrievableNoticeAndReusesItOnRedelivery() throws Exception {
        var repo = mock(DocumentRepository.class);
        var publisher = mock(EventPublisher.class);
        var storage = spy(new LocalStorageAdapter(storageDirectory.toString()));
        var service = new AdverseActionNoticeService(repo, publisher, storage, new AdverseActionNoticePdfRenderer());
        var applicant = new ApplicantDto("customer", "Jane", "Doe", null, null, null, null,
            null, null, null, null);
        var payload = new ApplicationDeclinedPayload("app", "dealer", "customer", applicant, null,
            null, null, null, List.of("Confirmed fraud in the application"), Instant.now());
        var metadata = ArgumentCaptor.forClass(DocumentMetadata.class);

        service.generateNotice("event-id", payload);

        verify(repo).save(metadata.capture());
        var saved = metadata.getValue();
        byte[] content = storage.retrieve(saved.getStorageLocation());
        var reader = new PdfReader(content);
        assertTrue(reader.getNumberOfPages() >= 3);
        var extractor = new PdfTextExtractor(reader);
        String text = extractor.getTextFromPage(1) + extractor.getTextFromPage(2) + extractor.getTextFromPage(3);
        assertTrue(text.contains("Jane Doe"));
        assertTrue(text.contains("Confirmed fraud in the application"));
        assertTrue(text.contains("Equal Credit Opportunity"));
        assertTrue(text.contains("No consumer reporting agency information"));
        assertTrue(text.contains("DRAFT"));
        assertFalse(text.contains("Credit Reporting Agency:"));
        reader.close();
        assertEquals(content.length, saved.getFileSizeBytes());
        assertEquals("application/pdf", saved.getContentType());
        assertTrue(saved.getFileName().endsWith(".pdf"));
        assertTrue(saved.getStorageLocation().endsWith(".pdf"));

        when(repo.findById(saved.getId())).thenReturn(Optional.of(saved));
        service.generateNotice("event-id", payload);
        verify(storage, times(1)).store(anyString(), any(), anyLong(), anyString());
        ArgumentCaptor<DomainEvent<AdverseActionGeneratedPayload>> events = ArgumentCaptor.captor();
        verify(publisher, times(2)).publish(events.capture());
        assertEquals(saved.getDocumentId(), events.getAllValues().getFirst().payload().adverseActionNoticeId());
        assertEquals(events.getAllValues().getFirst().payload().adverseActionNoticeId(),
            events.getAllValues().getLast().payload().adverseActionNoticeId());

        when(repo.findByDocumentId(saved.getDocumentId())).thenReturn(Optional.of(saved));
        var controller = new DocumentController(mock(StorageService.class), mock(DocumentUploadService.class), repo, storage);
        var response = controller.download(saved.getDocumentId());
        assertArrayEquals(content, response.getBody());
        assertEquals("application/pdf", response.getHeaders().getContentType().toString());
    }

    @Test
    void unknownNoticeReturnsNotFound() {
        var controller = new DocumentController(mock(StorageService.class), mock(DocumentUploadService.class),
            mock(DocumentRepository.class), mock(com.autolos.document.storage.StoragePort.class));
        var error = assertThrows(ResponseStatusException.class, () -> controller.download("unknown"));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    void legacyTextNoticeRemainsDownloadableOnRedelivery() {
        var repo = mock(DocumentRepository.class);
        var publisher = mock(EventPublisher.class);
        var storage = mock(com.autolos.document.storage.StoragePort.class);
        var renderer = mock(AdverseActionNoticePdfRenderer.class);
        var metadata = new DocumentMetadata();
        metadata.setCreatedAt(Instant.now());
        metadata.setContentType("text/plain");
        when(repo.findById(anyString())).thenReturn(Optional.of(metadata));
        var service = new AdverseActionNoticeService(repo, publisher, storage, renderer);
        var payload = new ApplicationDeclinedPayload("app", "dealer", "customer", null, null,
            null, null, null, List.of("reason"), Instant.now());

        service.generateNotice("legacy-event", payload);

        verifyNoInteractions(storage, renderer);
        verify(publisher).publish(any());
    }

    @Test
    void bureauAndCoApplicantDetailsAreRenderedWithoutInventingScoreData() throws Exception {
        var primary = new ApplicantDto("customer", "Jane", "Doe", null, null, null, null,
            null, null, null, null);
        var coApplicant = new ApplicantDto("co", "Alex", "Smith", null, null, null, null,
            null, null, null, null);
        var payload = new ApplicationDeclinedPayload("app", "dealer", "customer", primary, coApplicant,
            680, null, "Example Bureau", List.of("Reason one"), Instant.parse("2026-01-02T00:00:00Z"));
        var reader = new PdfReader(new AdverseActionNoticePdfRenderer().render("notice",
            Instant.parse("2026-01-03T00:00:00Z"), payload));
        var extractor = new PdfTextExtractor(reader);

        assertTrue(reader.getNumberOfPages() >= 3);
        String firstPage = extractor.getTextFromPage(1);
        String thirdPage = extractor.getTextFromPage(3);
        assertTrue(firstPage.contains("Alex Smith"));
        assertTrue(firstPage.contains("2026-01-02"));
        assertTrue(thirdPage.contains("Example Bureau"));
        assertTrue(thirdPage.contains("680"));
        assertTrue(thirdPage.contains("score date"));
        assertFalse(thirdPage.contains("250 - 900"));
        reader.close();
    }

    @Test
    void unsupportedCharactersFailInsteadOfSilentlyCorruptingName() {
        var applicant = new ApplicantDto("customer", "Jane", "\u674e", null, null, null, null,
            null, null, null, null);
        var payload = new ApplicationDeclinedPayload("app", "dealer", "customer", applicant, null,
            null, null, null, List.of("reason"), Instant.now());

        assertThrows(IllegalArgumentException.class,
            () -> new AdverseActionNoticePdfRenderer().render("notice", Instant.now(), payload));
    }
}
