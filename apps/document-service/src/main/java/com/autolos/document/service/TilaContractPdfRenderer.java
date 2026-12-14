package com.autolos.document.service;

import com.autolos.contracts.dto.TilaContractRequest;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

@Component
public class TilaContractPdfRenderer {

    private static final DecimalFormat CURRENCY = new DecimalFormat("$#,##0.00");
    private static final DecimalFormat PERCENT = new DecimalFormat("0.00'%'");

    private static final Font FONT_TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, Color.BLACK);
    private static final Font FONT_SUBTITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, Color.DARK_GRAY);
    private static final Font FONT_SECTION = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, Color.WHITE);
    private static final Font FONT_HEADER = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f, Color.BLACK);
    private static final Font FONT_DISCLOSURE = FontFactory.getFont(FontFactory.HELVETICA, 6.5f, Color.DARK_GRAY);
    private static final Font FONT_VALUE_LARGE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10.5f, Color.BLACK);
    private static final Font FONT_BODY = FontFactory.getFont(FontFactory.HELVETICA, 7.5f, Color.BLACK);
    private static final Font FONT_BODY_BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f, Color.BLACK);
    private static final Font FONT_LEGAL = FontFactory.getFont(FontFactory.HELVETICA, 6.2f, new Color(50, 50, 50));
    private static final Font FONT_LEGAL_BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 6.5f, Color.BLACK);
    private static final Font FONT_AUDIT = FontFactory.getFont(FontFactory.COURIER, 6.5f, Color.DARK_GRAY);

    public byte[] renderContractPdf(TilaContractRequest req) {
        Document document = new Document(PageSize.LETTER, 24, 24, 24, 24);
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        try {
            PdfWriter.getInstance(document, out);
            document.open();

            // =========================================================================
            // PAGE 1: TILA BOX, ITEMIZATION & PRELIMINARY SIGNATURES
            // =========================================================================

            // 1. Header Banner
            Paragraph title = new Paragraph("AUTO-LOS FINANCIAL SERVICES", FONT_TITLE);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Paragraph subtitle = new Paragraph("MOTOR VEHICLE RETAIL INSTALLMENT SALE CONTRACT - REGULATION Z DISCLOSURE (PAGE 1 OF 2)", FONT_SUBTITLE);
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(8f);
            document.add(subtitle);

            // 2. Deal Identification Block
            PdfPTable infoTable = new PdfPTable(2);
            infoTable.setWidthPercentage(100);
            infoTable.setWidths(new float[]{50f, 50f});
            infoTable.setSpacingAfter(6f);

            infoTable.addCell(createLabelValueCell("Buyer(s):", req.primaryBuyerName() + (req.coBuyerName() != null ? " / " + req.coBuyerName() : "")));
            infoTable.addCell(createLabelValueCell("Creditor / Seller:", req.dealerName()));
            infoTable.addCell(createLabelValueCell("Address:", req.buyerAddress() != null ? req.buyerAddress() : "On File"));
            infoTable.addCell(createLabelValueCell("Dealer Address:", req.dealerAddress() != null ? req.dealerAddress() : "On File"));
            infoTable.addCell(createLabelValueCell("Vehicle:", req.vehicleDescription() + " (Mileage: " + req.mileage() + ")"));
            infoTable.addCell(createLabelValueCell("VIN:", req.vin()));
            document.add(infoTable);

            // 3. Federal Truth-in-Lending Box Header
            PdfPTable tilaSectionHeader = new PdfPTable(1);
            tilaSectionHeader.setWidthPercentage(100);
            PdfPCell secCell = new PdfPCell(new Phrase("FEDERAL TRUTH-IN-LENDING DISCLOSURES (ANNUAL PERCENTAGE RATE & AMOUNTS)", FONT_SECTION));
            secCell.setBackgroundColor(new Color(30, 41, 59));
            secCell.setPadding(3.5f);
            secCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            tilaSectionHeader.addCell(secCell);
            document.add(tilaSectionHeader);

            // 4. Federal Box 4-Column Grid
            PdfPTable tilaBox = new PdfPTable(4);
            tilaBox.setWidthPercentage(100);
            tilaBox.setWidths(new float[]{25f, 25f, 25f, 25f});
            tilaBox.setSpacingAfter(5f);

            tilaBox.addCell(createTilaCell("ANNUAL PERCENTAGE RATE", "The cost of your credit as a yearly rate.", PERCENT.format(req.apr())));
            tilaBox.addCell(createTilaCell("FINANCE CHARGE", "The dollar amount the credit will cost you.", CURRENCY.format(req.financeCharge())));
            tilaBox.addCell(createTilaCell("AMOUNT FINANCED", "The amount of credit provided to you or on your behalf.", CURRENCY.format(req.amountFinanced())));
            tilaBox.addCell(createTilaCell("TOTAL OF PAYMENTS", "The amount you will have paid after all scheduled payments.", CURRENCY.format(req.totalOfPayments())));
            document.add(tilaBox);

            // 5. Payment Summary Box
            String firstPay = req.firstPaymentDate() != null ? req.firstPaymentDate().format(DateTimeFormatter.ISO_LOCAL_DATE) : "30 days from funding";
            PdfPTable scheduleTable = new PdfPTable(1);
            scheduleTable.setWidthPercentage(100);
            scheduleTable.setSpacingAfter(6f);

            PdfPCell schedCell = new PdfPCell();
            schedCell.setBorder(Rectangle.BOX);
            schedCell.setBorderWidth(1f);
            schedCell.setPadding(5f);
            schedCell.setBackgroundColor(new Color(248, 250, 252));

            schedCell.addElement(new Paragraph("Your Payment Schedule will be: " + req.tenorMonths() + " Monthly Payments of "
                    + CURRENCY.format(req.monthlyPayment()) + ", beginning on " + firstPay + ".", FONT_BODY_BOLD));
            schedCell.addElement(new Paragraph("Security: You are giving a security interest in the vehicle being purchased (VIN: " + req.vin() + ").", FONT_BODY));
            schedCell.addElement(new Paragraph("Late Charge: If a payment is more than 10 days late, you will be charged 5.00% of the unpaid installment or $25.00, whichever is less.", FONT_BODY));
            schedCell.addElement(new Paragraph("Prepayment: If you pay off early, you will not have to pay a penalty and are entitled to a refund of unearned finance charges under simple interest amortization.", FONT_BODY));
            scheduleTable.addCell(schedCell);
            document.add(scheduleTable);

            // 6. Itemization of Amount Financed
            PdfPTable itemHeader = new PdfPTable(1);
            itemHeader.setWidthPercentage(100);
            PdfPCell itemSecCell = new PdfPCell(new Phrase("ITEMIZATION OF AMOUNT FINANCED", FONT_SECTION));
            itemSecCell.setBackgroundColor(new Color(30, 41, 59));
            itemSecCell.setPadding(3.5f);
            itemSecCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            itemHeader.addCell(itemSecCell);
            document.add(itemHeader);

            PdfPTable itemTable = new PdfPTable(2);
            itemTable.setWidthPercentage(100);
            itemTable.setWidths(new float[]{75f, 25f});
            itemTable.setSpacingAfter(8f);

            addItemRow(itemTable, "1. Cash Price of Motor Vehicle (including sales tax & dealer accessories)", req.cashPrice(), false);
            BigDecimal totalDown = req.downPayment().add(req.netTradeAllowance());
            addItemRow(itemTable, "2. Total Down Payment (Cash: " + CURRENCY.format(req.downPayment()) + ", Net Trade Equity: " + CURRENCY.format(req.netTradeAllowance()) + ")", totalDown.negate(), false);
            BigDecimal unpaidBalance = req.cashPrice().subtract(totalDown);
            addItemRow(itemTable, "3. Unpaid Balance of Cash Price (Line 1 minus Line 2)", unpaidBalance, true);
            addItemRow(itemTable, "4. Optional GAP Protection Program Financed", req.gapInsuranceAmount() != null ? req.gapInsuranceAmount() : BigDecimal.ZERO, false);
            addItemRow(itemTable, "5. Optional Vehicle Extended Service Contract / Warranty Financed", req.warrantyAmount() != null ? req.warrantyAmount() : BigDecimal.ZERO, false);
            int line = 6;
            if (req.dealDetails() != null) {
                for (var fee : req.dealDetails().fees()) {
                    if (fee.includedInAmountFinanced()) {
                        String payee = fee.paidTo() == null || fee.paidTo().isBlank() ? "" : " (" + fee.paidTo() + ")";
                        addItemRow(itemTable, line++ + ". " + fee.description() + payee,
                                fee.amount() != null ? fee.amount() : BigDecimal.ZERO, false);
                    }
                }
            }
            addItemRow(itemTable, line + ". TOTAL AMOUNT FINANCED", req.amountFinanced(), true);
            document.add(itemTable);

            // 7. Electronic Signature Audit Blocks (Page 1)
            PdfPTable signTable = new PdfPTable(2);
            signTable.setWidthPercentage(100);
            signTable.setWidths(new float[]{50f, 50f});
            signTable.addCell(createSignatureCell("PRIMARY BUYER SIGNATURE", req.primaryBuyerName(), req.primarySignatureId(), req.primarySignatureTimestamp(), req.primarySignatureIp()));
            signTable.addCell(createCoBuyerSignatureCell(req));
            document.add(signTable);

            // =========================================================================
            // PAGE 2: PAYMENT SCHEDULE DETAILS & LEGAL TERMS AND CONDITIONS
            // =========================================================================
            document.newPage();

            Paragraph p2Header = new Paragraph("PAYMENT SCHEDULE BREAKDOWN & CONTRACT TERMS AND CONDITIONS (PAGE 2 OF 2)", FONT_SUBTITLE);
            p2Header.setAlignment(Element.ALIGN_CENTER);
            p2Header.setSpacingAfter(6f);
            document.add(p2Header);

            // 1. Payment Schedule Breakdown Table
            PdfPTable schedSectionHeader = new PdfPTable(1);
            schedSectionHeader.setWidthPercentage(100);
            PdfPCell schedHeadCell = new PdfPCell(new Phrase("PROJECTED AMORTIZATION PAYMENT SCHEDULE (REPRESENTATIVE PERIODS)", FONT_SECTION));
            schedHeadCell.setBackgroundColor(new Color(30, 41, 59));
            schedHeadCell.setPadding(3.5f);
            schedHeadCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            schedSectionHeader.addCell(schedHeadCell);
            document.add(schedSectionHeader);

            PdfPTable amortTable = new PdfPTable(5);
            amortTable.setWidthPercentage(100);
            amortTable.setWidths(new float[]{15f, 22f, 21f, 21f, 21f});
            amortTable.setSpacingAfter(8f);

            addAmortHeader(amortTable, "Pmt #");
            addAmortHeader(amortTable, "Due Date");
            addAmortHeader(amortTable, "Payment Amount");
            addAmortHeader(amortTable, "Est. Principal");
            addAmortHeader(amortTable, "Est. Interest");

            // Build representative payment schedule rows (First 3, Middle, Final)
            LocalDate startDate = req.firstPaymentDate() != null ? req.firstPaymentDate() : LocalDate.now().plusMonths(1).withDayOfMonth(1);
            BigDecimal monthlyRate = req.apr().divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP).divide(BigDecimal.valueOf(12), 8, RoundingMode.HALF_UP);
            BigDecimal balance = req.amountFinanced();

            for (int pmt = 1; pmt <= Math.min(req.tenorMonths(), 4); pmt++) {
                LocalDate dueDate = startDate.plusMonths(pmt - 1);
                BigDecimal interest = balance.multiply(monthlyRate).setScale(2, RoundingMode.HALF_UP);
                BigDecimal principal = req.monthlyPayment().subtract(interest).setScale(2, RoundingMode.HALF_UP);
                balance = balance.subtract(principal).max(BigDecimal.ZERO);

                addAmortRow(amortTable, String.valueOf(pmt), dueDate.format(DateTimeFormatter.ISO_LOCAL_DATE), CURRENCY.format(req.monthlyPayment()), CURRENCY.format(principal), CURRENCY.format(interest));
            }

            if (req.tenorMonths() > 5) {
                addAmortRow(amortTable, "...", "Monthly on the 1st", CURRENCY.format(req.monthlyPayment()), "Amortized", "Simple Interest");
                LocalDate finalDue = startDate.plusMonths(req.tenorMonths() - 1);
                addAmortRow(amortTable, String.valueOf(req.tenorMonths()), finalDue.format(DateTimeFormatter.ISO_LOCAL_DATE), CURRENCY.format(req.monthlyPayment()), "Matures", "$0.00");
            }
            document.add(amortTable);

            // 2. Comprehensive Terms & Conditions Sections
            PdfPTable tcSectionHeader = new PdfPTable(1);
            tcSectionHeader.setWidthPercentage(100);
            PdfPCell tcHeadCell = new PdfPCell(new Phrase("TERMS AND CONDITIONS", FONT_SECTION));
            tcHeadCell.setBackgroundColor(new Color(30, 41, 59));
            tcHeadCell.setPadding(3.5f);
            tcHeadCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            tcSectionHeader.addCell(tcHeadCell);
            document.add(tcSectionHeader);

            PdfPTable tcTable = new PdfPTable(1);
            tcTable.setWidthPercentage(100);
            tcTable.setSpacingAfter(8f);

            PdfPCell tcCell = new PdfPCell();
            tcCell.setBorder(Rectangle.BOX);
            tcCell.setBorderWidth(1f);
            tcCell.setPadding(5f);
            tcCell.setBackgroundColor(new Color(250, 250, 250));

            appendLegalParagraph(tcCell, "1. PROMISE TO PAY & SIMPLE INTEREST:", 
                    "You promise to pay the Total Amount Financed plus Finance Charge at the Annual Percentage Rate disclosed on Page 1 until paid in full. Finance charges accrue daily on the unpaid principal balance under a 365-day simple interest year.");

            appendLegalParagraph(tcCell, "2. COLLATERAL & COMPREHENSIVE INSURANCE REQUIREMENTS:", 
                    "You grant Creditor a first-priority purchase-money security interest in the Vehicle and any proceeds. You agree to maintain continuous collision and comprehensive physical damage insurance naming Creditor as sole Loss Payee with a maximum deductible of $1,000. Failure to maintain required insurance constitutes default, entitling Creditor to obtain collateral protection insurance (forced-place) at your expense.");

            appendLegalParagraph(tcCell, "3. DEFAULT, ACCELERATION & REPOSSESSION:", 
                    "You will be in default if: (a) you fail to make any payment when due; (b) you file bankruptcy or become insolvent; (c) you provide materially false credit or financial information; or (d) the vehicle is seized, confiscated, or placed at risk of forfeiture. Upon default, Creditor may accelerate the entire unpaid balance and take immediate possession of the Vehicle as permitted by applicable state law without prior judicial demand.");

            appendLegalParagraph(tcCell, "4. WARRANTIES & AS-IS EXCLUSION:", 
                    "Unless Seller executes a separate written warranty or service contract, Seller disclaims all warranties, express or implied, including merchantability or fitness for a particular purpose. This does not affect manufacturer warranties in force.");

            appendLegalParagraph(tcCell, "5. BINDING ARBITRATION & CLASS ACTION WAIVER:", 
                    "Any dispute, claim, or controversy arising out of this Contract shall be resolved via binding individual arbitration administered by the American Arbitration Association (AAA) under its Consumer Arbitration Rules. YOU EXPRESSLY WAIVE ANY RIGHT TO COMMENCE, JOIN, OR PARTICIPATE AS A CLASS REPRESENTATIVE OR CLASS MEMBER IN ANY CLASS-WIDE ARBITRATION OR COURT PROCEEDING.");

            tcTable.addCell(tcCell);
            document.add(tcTable);

            // 3. Final Legal Notice & Counter-Signature
            PdfPTable finalNotice = new PdfPTable(1);
            finalNotice.setWidthPercentage(100);
            finalNotice.setSpacingAfter(6f);
            PdfPCell noticeCell = new PdfPCell();
            noticeCell.setBorder(Rectangle.NO_BORDER);
            noticeCell.addElement(new Paragraph("NOTICE TO THE BUYER: 1. Do not sign this contract before you read it or if it contains any blank spaces. 2. You are entitled to an exact copy of the contract you sign. 3. Under the law you have the right to pay off in advance the full amount due and obtain a partial refund of the finance charge under simple interest calculations.", FONT_LEGAL_BOLD));
            finalNotice.addCell(noticeCell);
            document.add(finalNotice);

            PdfPTable closingSignTable = new PdfPTable(2);
            closingSignTable.setWidthPercentage(100);
            closingSignTable.setWidths(new float[]{50f, 50f});

            closingSignTable.addCell(createSignatureCell("BUYER ACKNOWLEDGEMENT & ACCEPTANCE", req.primaryBuyerName(), req.primarySignatureId(), req.primarySignatureTimestamp(), req.primarySignatureIp()));
            closingSignTable.addCell(createSignatureCell("SELLER / CREDITOR ACCEPTANCE", req.dealerName(), "DEALER-OFFICER-AUTH", req.primarySignatureTimestamp() != null ? req.primarySignatureTimestamp() : "PENDING_EXECUTION", "127.0.0.1"));
            document.add(closingSignTable);

            document.close();
            return out.toByteArray();
        } catch (DocumentException e) {
            throw new RuntimeException("Failed to render TILA Contract PDF", e);
        }
    }

    private PdfPCell createTilaCell(String header, String description, String value) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.BOX);
        cell.setBorderWidth(1.5f);
        cell.setPadding(5f);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);

        Paragraph pHeader = new Paragraph(header, FONT_HEADER);
        pHeader.setAlignment(Element.ALIGN_CENTER);
        cell.addElement(pHeader);

        Paragraph pDesc = new Paragraph(description, FONT_DISCLOSURE);
        pDesc.setAlignment(Element.ALIGN_CENTER);
        pDesc.setSpacingAfter(3f);
        cell.addElement(pDesc);

        Paragraph pVal = new Paragraph(value, FONT_VALUE_LARGE);
        pVal.setAlignment(Element.ALIGN_CENTER);
        cell.addElement(pVal);

        return cell;
    }

    private PdfPCell createLabelValueCell(String label, String value) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPadding(1.5f);
        Paragraph p = new Paragraph();
        p.add(new Chunk(label + " ", FONT_BODY_BOLD));
        p.add(new Chunk(value != null ? value : "N/A", FONT_BODY));
        cell.addElement(p);
        return cell;
    }

    private void addItemRow(PdfPTable table, String description, BigDecimal amount, boolean bold) {
        PdfPCell descCell = new PdfPCell(new Phrase(description, bold ? FONT_BODY_BOLD : FONT_BODY));
        descCell.setPadding(2.5f);
        descCell.setBorder(Rectangle.BOTTOM);
        descCell.setBorderColor(Color.LIGHT_GRAY);

        PdfPCell valCell = new PdfPCell(new Phrase(CURRENCY.format(amount), bold ? FONT_BODY_BOLD : FONT_BODY));
        valCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        valCell.setPadding(2.5f);
        valCell.setBorder(Rectangle.BOTTOM);
        valCell.setBorderColor(Color.LIGHT_GRAY);

        table.addCell(descCell);
        table.addCell(valCell);
    }

    private void addAmortHeader(PdfPTable table, String title) {
        PdfPCell cell = new PdfPCell(new Phrase(title, FONT_HEADER));
        cell.setBackgroundColor(new Color(241, 245, 249));
        cell.setPadding(3f);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setBorder(Rectangle.BOX);
        cell.setBorderColor(Color.LIGHT_GRAY);
        table.addCell(cell);
    }

    private void addAmortRow(PdfPTable table, String col1, String col2, String col3, String col4, String col5) {
        table.addCell(createAmortCell(col1, Element.ALIGN_CENTER));
        table.addCell(createAmortCell(col2, Element.ALIGN_CENTER));
        table.addCell(createAmortCell(col3, Element.ALIGN_RIGHT));
        table.addCell(createAmortCell(col4, Element.ALIGN_RIGHT));
        table.addCell(createAmortCell(col5, Element.ALIGN_RIGHT));
    }

    private PdfPCell createAmortCell(String text, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, FONT_BODY));
        cell.setPadding(2.5f);
        cell.setHorizontalAlignment(alignment);
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColor(Color.LIGHT_GRAY);
        return cell;
    }

    private void appendLegalParagraph(PdfPCell cell, String title, String body) {
        Paragraph p = new Paragraph();
        p.add(new Chunk(title + " ", FONT_LEGAL_BOLD));
        p.add(new Chunk(body + "\n\n", FONT_LEGAL));
        cell.addElement(p);
    }

    private PdfPCell createSignatureCell(String title, String signerName, String sigId, String timestamp, String ip) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.BOX);
        cell.setBorderWidth(1f);
        cell.setPadding(5f);

        if (signerName == null || signerName.isBlank()) {
            cell.addElement(new Paragraph(title + " (N/A)", FONT_HEADER));
            return cell;
        }

        cell.addElement(new Paragraph(title, FONT_HEADER));

        if (sigId != null && !sigId.isBlank()) {
            cell.addElement(new Paragraph("[DIGITALLY SIGNED]", FONT_BODY_BOLD));
            cell.addElement(new Paragraph("Signer: " + signerName, FONT_BODY));
            cell.addElement(new Paragraph("Audit ID: " + sigId, FONT_AUDIT));
            cell.addElement(new Paragraph("Timestamp: " + timestamp, FONT_AUDIT));
            cell.addElement(new Paragraph("IP Address: " + (ip != null ? ip : "127.0.0.1"), FONT_AUDIT));
        } else {
            cell.addElement(new Paragraph("\n\nX ____________________________________", FONT_BODY_BOLD));
            cell.addElement(new Paragraph(signerName + " (Pending Signature)", FONT_DISCLOSURE));
        }

        return cell;
    }

    private PdfPCell createCoBuyerSignatureCell(TilaContractRequest req) {
        String names = req.coBuyerName();
        if (names == null || names.isBlank()) {
            return createSignatureCell("CO-BUYER SIGNATURE", null, null, null, null);
        }
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.BOX);
        cell.setBorderWidth(1f);
        cell.setPadding(5f);
        String[] coBuyers = names.split("\\s*/\\s*");
        for (String coBuyer : coBuyers) {
            cell.addElement(new Paragraph("CO-BUYER SIGNATURE", FONT_HEADER));
            if (req.coBuyerSignatureId() != null && !req.coBuyerSignatureId().isBlank()) {
                cell.addElement(new Paragraph("[DIGITALLY SIGNED]", FONT_BODY_BOLD));
                cell.addElement(new Paragraph("Signer: " + coBuyer, FONT_BODY));
                cell.addElement(new Paragraph("Audit ID: " + req.coBuyerSignatureId(), FONT_AUDIT));
                cell.addElement(new Paragraph("Timestamp: " + req.coBuyerSignatureTimestamp(), FONT_AUDIT));
                cell.addElement(new Paragraph("IP Address: " + (req.coBuyerSignatureIp() != null ? req.coBuyerSignatureIp() : "127.0.0.1"), FONT_AUDIT));
            } else {
                cell.addElement(new Paragraph("\n\nX ____________________________________", FONT_BODY_BOLD));
                cell.addElement(new Paragraph(coBuyer + " (Pending Signature)", FONT_DISCLOSURE));
            }
        }
        return cell;
    }
}
