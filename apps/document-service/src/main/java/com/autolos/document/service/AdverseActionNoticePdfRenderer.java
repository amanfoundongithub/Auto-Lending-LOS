package com.autolos.document.service;

import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.events.ApplicationDeclinedPayload;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

@Component
public class AdverseActionNoticePdfRenderer {
    private static final Color NAVY = new Color(21, 50, 75);
    private static final Color SLATE = new Color(86, 101, 116);
    private static final Font TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, NAVY);
    private static final Font SECTION = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, NAVY);
    private static final Font BODY = FontFactory.getFont(FontFactory.HELVETICA, 10.5f, Color.BLACK);
    private static final Font SMALL = FontFactory.getFont(FontFactory.HELVETICA, 9, SLATE);
    private static final Font BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10.5f, NAVY);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ISO_LOCAL_DATE.withZone(ZoneOffset.UTC);

    public byte[] render(String noticeId, Instant generatedAt, ApplicationDeclinedPayload payload) {
        if (payload.primaryApplicant() == null) {
            throw new IllegalArgumentException("Primary applicant is required for adverse action notice");
        }
        Document document = new Document(PageSize.LETTER, 54, 54, 52, 54);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            PdfWriter writer = PdfWriter.getInstance(document, output);
            writer.setPageEvent(new NoticeFooter(noticeId));
            document.open();

            heading(document, "Statement of Credit Denial", "Decision and principal reasons");
            paragraph(document, "This notice relates to the credit application identified below. "
                + "The application was declined. Please retain this notice with your application records.");
            field(document, "Notice reference", noticeId);
            field(document, "Application reference", payload.applicationId());
            field(document, "Notice generated (UTC)", DATE.format(generatedAt));
            field(document, "Decision date (UTC)", payload.declinedAt() == null ? "Not provided" : DATE.format(payload.declinedAt()));
            field(document, "Primary applicant", name(payload.primaryApplicant()));
            for (ApplicantDto coApplicant : payload.coApplicants()) {
                field(document, "Co-applicant", name(coApplicant));
            }
            section(document, "Principal reason(s) for the decision");
            if (payload.adverseReasons().isEmpty()) {
                paragraph(document, "No principal reason was supplied with the decision. "
                    + "The notice requires review before it is sent.");
            } else {
                int number = 1;
                for (String reason : payload.adverseReasons().stream().limit(4).toList()) {
                    paragraph(document, number++ + ". " + reason);
                }
            }
            paragraph(document, "The reasons above are the reasons supplied with the decision. "
                + "This document does not include investigation notes or supporting evidence.");

            document.newPage();
            heading(document, "Equal Credit Opportunity", "Information about your application");
            section(document, "Nondiscrimination");
            paragraph(document, "The federal Equal Credit Opportunity Act prohibits creditors from "
                + "discriminating against credit applicants on the basis of race, color, religion, "
                + "national origin, sex, marital status, or age (provided the applicant has the capacity "
                + "to enter into a binding contract); because all or part of the applicant's income "
                + "derives from a public assistance program; or because the applicant has in good faith "
                + "exercised any right under the Consumer Credit Protection Act.");
            section(document, "Reviewing this decision");
            paragraph(document, "Review the application reference and the principal reasons on the first "
                + "page. If you believe information associated with your application is inaccurate, "
                + "contact the creditor using its verified customer-service contact details. Refer to "
                + "the application and notice references when making an inquiry.");
            paragraph(document, "Do not send sensitive identifiers or financial documents through an "
                + "unverified channel. Ask the creditor for a secure way to provide information.");
            section(document, "Questions about this notice");
            paragraph(document, "The creditor can explain its application process and how to ask about "
                + "the decision. This notice does not promise that a decision will be changed or that "
                + "a new application will be approved.");

            document.newPage();
            heading(document, "Consumer Report Information", "Decision data and next steps");
            if (payload.creditBureauName() != null && !payload.creditBureauName().isBlank()) {
                section(document, "Consumer reporting agency identified in decision data");
                field(document, "Agency", payload.creditBureauName());
                if (payload.primaryCreditScore() != null) {
                    field(document, "Primary applicant credit score", payload.primaryCreditScore().toString());
                } else {
                    paragraph(document, "A primary applicant credit score was not provided with the decision.");
                }
                paragraph(document, "The decision data does not include the agency's contact information, "
                    + "score range, score date, or score factors. These details require verification before "
                    + "the notice is sent.");
                paragraph(document, "If a consumer report was used, applicable law may provide rights "
                    + "to obtain a copy of the report and dispute inaccurate or incomplete information. "
                    + "Contact the identified agency using independently verified contact details.");
            } else {
                section(document, "Consumer reporting agency");
                paragraph(document, "No consumer reporting agency information was provided with this "
                    + "decision. This does not establish whether a consumer report was used.");
            }
            section(document, "Keep this notice");
            paragraph(document, "Keep all pages together. The notice reference and application reference "
                + "can help the creditor locate the relevant decision. The information shown is limited "
                + "to the data supplied to the document service.");
            section(document, "Important");
            paragraph(document, "This is a draft system-generated template. The creditor must verify "
                + "the reasons, disclosures, contact details, and applicable requirements before sending "
                + "it to an applicant.");

            document.close();
            return output.toByteArray();
        } catch (DocumentException e) {
            throw new IllegalStateException("Failed to render adverse action notice " + noticeId, e);
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
    }

    private static String name(ApplicantDto applicant) {
        if (applicant == null || applicant.firstName() == null || applicant.lastName() == null) {
            throw new IllegalArgumentException("Applicant name is required for adverse action notice");
        }
        return applicant.firstName() + " " + applicant.lastName();
    }

    private static void heading(Document document, String title, String subtitle) throws DocumentException {
        Paragraph heading = new Paragraph(title, TITLE);
        heading.setSpacingAfter(4);
        document.add(heading);
        Paragraph subheading = new Paragraph(subtitle, SMALL);
        subheading.setSpacingAfter(20);
        document.add(subheading);
    }

    private static void section(Document document, String title) throws DocumentException {
        Paragraph heading = new Paragraph(title, SECTION);
        heading.setSpacingBefore(14);
        heading.setSpacingAfter(8);
        document.add(heading);
    }

    private static void paragraph(Document document, String text) throws DocumentException {
        requireSupportedCharacters(text);
        Paragraph paragraph = new Paragraph(text, BODY);
        paragraph.setLeading(16);
        paragraph.setSpacingAfter(10);
        document.add(paragraph);
    }

    private static void field(Document document, String label, String value) throws DocumentException {
        if (value != null) {
            requireSupportedCharacters(value);
        }
        Paragraph paragraph = new Paragraph();
        paragraph.add(new Phrase(label + ": ", BOLD));
        paragraph.add(new Phrase(value == null ? "Not provided" : value, BODY));
        paragraph.setLeading(16);
        paragraph.setSpacingAfter(4);
        document.add(paragraph);
    }

    private static void requireSupportedCharacters(String text) {
        var font = BODY.getCalculatedBaseFont(false);
        if (text.codePoints().anyMatch(codePoint -> !font.charExists(codePoint))) {
            throw new IllegalArgumentException("Notice contains characters unsupported by the PDF font");
        }
    }

    private static final class NoticeFooter extends PdfPageEventHelper {
        private final String noticeId;

        private NoticeFooter(String noticeId) {
            this.noticeId = noticeId;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            com.lowagie.text.pdf.ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_LEFT,
                new Phrase("DRAFT - REQUIRES COMPLIANCE REVIEW | " + noticeId, SMALL),
                document.left(), 30, 0);
            com.lowagie.text.pdf.ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_RIGHT,
                new Phrase("Page " + writer.getPageNumber(), SMALL), document.right(), 30, 0);
        }
    }
}
