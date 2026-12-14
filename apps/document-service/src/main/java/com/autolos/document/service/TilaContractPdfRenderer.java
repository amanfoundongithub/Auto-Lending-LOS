package com.autolos.document.service;

import com.autolos.contracts.dto.TilaContractRequest;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.List;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

@Component
public class TilaContractPdfRenderer {

    private static final Color NAVY = new Color(21, 50, 75);
    private static final Color TEAL = new Color(8, 126, 139);
    private static final Color GOLD = new Color(196, 137, 47);
    private static final Color INK = new Color(31, 41, 55);
    private static final Color SLATE = new Color(86, 101, 116);
    private static final Color PALE_BLUE = new Color(239, 245, 249);
    private static final Color PALE_TEAL = new Color(231, 245, 244);
    private static final Color PALE_GOLD = new Color(251, 246, 235);
    private static final Color LINE = new Color(211, 222, 230);

    private static final DecimalFormat CURRENCY = new DecimalFormat("$#,##0.00");
    private static final DecimalFormat PERCENT = new DecimalFormat("0.00'%'");

    private static final Font FONT_TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15, NAVY);
    private static final Font FONT_SUBTITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, SLATE);
    private static final Font FONT_SECTION = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, Color.WHITE);
    private static final Font FONT_HEADER = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f, NAVY);
    private static final Font FONT_TABLE_HEADER = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.2f, Color.WHITE);
    private static final Font FONT_DISCLOSURE = FontFactory.getFont(FontFactory.HELVETICA, 6.5f, SLATE);
    private static final Font FONT_VALUE_LARGE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11f, TEAL);
    private static final Font FONT_BODY = FontFactory.getFont(FontFactory.HELVETICA, 7.5f, INK);
    private static final Font FONT_BODY_BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f, NAVY);
    private static final Font FONT_STATUS_SIGNED = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f, TEAL);
    private static final Font FONT_STATUS_PENDING = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f, GOLD);
    private static final Font FONT_LEGAL = FontFactory.getFont(FontFactory.HELVETICA, 6.2f, INK);
    private static final Font FONT_LEGAL_BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 6.5f, NAVY);
    private static final Font FONT_AUDIT = FontFactory.getFont(FontFactory.COURIER, 6.3f, SLATE);
    private static final Font FONT_FOOTER = FontFactory.getFont(FontFactory.HELVETICA, 6.2f, SLATE);

    public byte[] renderContractPdf(TilaContractRequest req) {
        Document document = new Document(PageSize.LETTER, 24, 24, 24, 24);
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        try {
            PdfWriter writer = PdfWriter.getInstance(document, out);
            writer.setPageEvent(new ContractFooter());
            document.open();

            // =========================================================================
            // PAGE 1: TILA BOX, ITEMIZATION & PRELIMINARY SIGNATURES
            // =========================================================================

            // 1. Header Banner
            Paragraph title = new Paragraph("AUTO-LOS FINANCIAL SERVICES", FONT_TITLE);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(2f);
            document.add(title);

            PdfPTable brandRule = new PdfPTable(1);
            brandRule.setWidthPercentage(18);
            brandRule.setHorizontalAlignment(Element.ALIGN_CENTER);
            brandRule.setSpacingAfter(4f);
            PdfPCell brandAccent = new PdfPCell(new Phrase(" "));
            brandAccent.setBorder(Rectangle.NO_BORDER);
            brandAccent.setFixedHeight(2.5f);
            brandAccent.setBackgroundColor(GOLD);
            brandRule.addCell(brandAccent);
            document.add(brandRule);

            Paragraph subtitle = new Paragraph("MOTOR VEHICLE RETAIL INSTALLMENT SALE CONTRACT - REGULATION Z DISCLOSURE (PAGE 1 OF 3)", FONT_SUBTITLE);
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
            secCell.setBackgroundColor(NAVY);
            secCell.setBorderColor(TEAL);
            secCell.setPadding(5f);
            secCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            tilaSectionHeader.addCell(secCell);
            document.add(tilaSectionHeader);

            // 4. Federal Box 4-Column Grid
            PdfPTable tilaBox = new PdfPTable(4);
            tilaBox.setWidthPercentage(100);
            tilaBox.setWidths(new float[]{25f, 25f, 25f, 25f});
            tilaBox.setSpacingAfter(5f);

            tilaBox.addCell(createTilaCell("ANNUAL PERCENTAGE RATE", "The cost of your credit as a yearly rate.", PERCENT.format(req.apr()), PALE_BLUE));
            tilaBox.addCell(createTilaCell("FINANCE CHARGE", "The dollar amount the credit will cost you.", CURRENCY.format(req.financeCharge()), PALE_GOLD));
            tilaBox.addCell(createTilaCell("AMOUNT FINANCED", "The amount of credit provided to you or on your behalf.", CURRENCY.format(req.amountFinanced()), PALE_TEAL));
            tilaBox.addCell(createTilaCell("TOTAL OF PAYMENTS", "The amount you will have paid after all scheduled payments.", CURRENCY.format(req.totalOfPayments()), PALE_BLUE));
            document.add(tilaBox);

            // 5. Payment Summary Box
            String firstPay = req.firstPaymentDate() != null ? req.firstPaymentDate().format(DateTimeFormatter.ISO_LOCAL_DATE) : "30 days from funding";
            PdfPTable scheduleTable = new PdfPTable(1);
            scheduleTable.setWidthPercentage(100);
            scheduleTable.setSpacingAfter(6f);

            PdfPCell schedCell = new PdfPCell();
            schedCell.setBorder(Rectangle.BOX);
            schedCell.setBorderWidth(1f);
            schedCell.setBorderColor(TEAL);
            schedCell.setPadding(7f);
            schedCell.setBackgroundColor(PALE_TEAL);

            Paragraph scheduleSummary = new Paragraph();
            scheduleSummary.add(new Chunk("Your Payment Schedule: ", FONT_BODY_BOLD));
            scheduleSummary.add(new Chunk(req.tenorMonths() + " monthly payments of " + CURRENCY.format(req.monthlyPayment()), FONT_VALUE_LARGE));
            scheduleSummary.add(new Chunk(", beginning on " + firstPay + ".", FONT_BODY_BOLD));
            scheduleSummary.setSpacingAfter(2f);
            schedCell.addElement(scheduleSummary);
            schedCell.addElement(new Paragraph("Security: You are giving a security interest in the vehicle being purchased (VIN: " + req.vin() + ").", FONT_BODY));
            schedCell.addElement(new Paragraph("Late Charge: If a payment is more than 10 days late, you will be charged 5.00% of the unpaid installment or $25.00, whichever is less.", FONT_BODY));
            schedCell.addElement(new Paragraph("Prepayment: If you pay off early, you will not have to pay a penalty and are entitled to a refund of unearned finance charges under simple interest amortization.", FONT_BODY));
            scheduleTable.addCell(schedCell);
            document.add(scheduleTable);

            // 6. Itemization of Amount Financed
            PdfPTable itemHeader = new PdfPTable(1);
            itemHeader.setWidthPercentage(100);
            PdfPCell itemSecCell = new PdfPCell(new Phrase("ITEMIZATION OF AMOUNT FINANCED", FONT_SECTION));
            itemSecCell.setBackgroundColor(NAVY);
            itemSecCell.setBorderColor(TEAL);
            itemSecCell.setPadding(5f);
            itemSecCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            itemHeader.addCell(itemSecCell);
            document.add(itemHeader);

            PdfPTable itemTable = new PdfPTable(2);
            itemTable.setWidthPercentage(100);
            itemTable.setWidths(new float[]{75f, 25f});
            itemTable.setSpacingAfter(8f);

            addItemRow(itemTable, "1. Cash Price of Motor Vehicle (including dealer-installed accessories)", req.cashPrice(), false);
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
            List<com.autolos.contracts.dto.TilaSignerSignature> coBuyers = getCoBuyers(req);
            int coBuyerCount = coBuyers.size();
            PdfPTable signTable = new PdfPTable(2);
            signTable.setWidthPercentage(100);
            signTable.setWidths(new float[]{50f, 50f});
            signTable.setKeepTogether(true);
            signTable.setSplitRows(false);
            signTable.addCell(createSignatureCell("PRIMARY BUYER SIGNATURE", req.primaryBuyerName(), req.primarySignatureId(), req.primarySignatureTimestamp(), req.primarySignatureIp()));
            for (int i = 0; i < coBuyerCount; i++) {
                var coBuyer = coBuyers.get(i);
                signTable.addCell(createSignatureCell("CO-BUYER " + (i + 1) + " SIGNATURE", coBuyer.signerName(), coBuyer.auditId(), coBuyer.timestamp(), coBuyer.ipAddress()));
            }
            if (coBuyerCount == 0) signTable.addCell(createSignatureCell("CO-BUYER SIGNATURE", null, null, null, null));
            if (coBuyerCount > 0 && (coBuyerCount + 1) % 2 != 0) signTable.addCell(createSignatureFillerCell());
            signTable.completeRow();
            document.add(signTable);

            // =========================================================================
            // PAGE 2: PAYMENT SCHEDULE DETAILS
            // =========================================================================
            document.newPage();

            Paragraph p2Header = new Paragraph("PAYMENT SCHEDULE & PAYMENT OVERVIEW (PAGE 2 OF 3)", FONT_SUBTITLE);
            p2Header.setAlignment(Element.ALIGN_CENTER);
            p2Header.setSpacingAfter(6f);
            document.add(p2Header);

            // 1. Payment Schedule Breakdown Table
            PdfPTable schedSectionHeader = new PdfPTable(1);
            schedSectionHeader.setWidthPercentage(100);
            PdfPCell schedHeadCell = new PdfPCell(new Phrase("PROJECTED AMORTIZATION PAYMENT SCHEDULE (REPRESENTATIVE PERIODS)", FONT_SECTION));
            schedHeadCell.setBackgroundColor(NAVY);
            schedHeadCell.setBorderColor(TEAL);
            schedHeadCell.setPadding(5f);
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
            BigDecimal firstPrincipal = BigDecimal.ZERO;
            BigDecimal firstInterest = BigDecimal.ZERO;

            for (int pmt = 1; pmt <= Math.min(req.tenorMonths(), 4); pmt++) {
                LocalDate dueDate = startDate.plusMonths(pmt - 1);
                BigDecimal interest = balance.multiply(monthlyRate).setScale(2, RoundingMode.HALF_UP);
                BigDecimal principal = req.monthlyPayment().subtract(interest).setScale(2, RoundingMode.HALF_UP);
                if (pmt == 1) {
                    firstPrincipal = principal;
                    firstInterest = interest;
                }
                balance = balance.subtract(principal).max(BigDecimal.ZERO);

                addAmortRow(amortTable, String.valueOf(pmt), dueDate.format(DateTimeFormatter.ISO_LOCAL_DATE), CURRENCY.format(req.monthlyPayment()), CURRENCY.format(principal), CURRENCY.format(interest));
            }

            if (req.tenorMonths() > 5) {
                addAmortRow(amortTable, "5 - " + (req.tenorMonths() - 1), "Monthly on the 1st", CURRENCY.format(req.monthlyPayment()), "Amortized", "Simple Interest");
                LocalDate finalDue = startDate.plusMonths(req.tenorMonths() - 1);
                addAmortRow(amortTable, String.valueOf(req.tenorMonths()), finalDue.format(DateTimeFormatter.ISO_LOCAL_DATE), CURRENCY.format(req.monthlyPayment()), "Matures", "$0.00");
            }
            document.add(amortTable);

            addSectionBanner(document, "ESTIMATED FIRST PAYMENT BREAKDOWN");
            BigDecimal paymentBase = req.monthlyPayment().signum() > 0 ? req.monthlyPayment() : BigDecimal.ONE;
            float principalShare = firstPrincipal.multiply(BigDecimal.valueOf(100))
                    .divide(paymentBase, 2, RoundingMode.HALF_UP).floatValue();
            principalShare = Math.max(1f, Math.min(99f, principalShare));
            PdfPTable breakdownBar = new PdfPTable(2);
            breakdownBar.setWidthPercentage(100);
            breakdownBar.setWidths(new float[]{principalShare, 100f - principalShare});
            breakdownBar.setSpacingAfter(5f);
            PdfPCell principalPart = new PdfPCell(new Phrase("PRINCIPAL  " + CURRENCY.format(firstPrincipal), FONT_TABLE_HEADER));
            principalPart.setBackgroundColor(TEAL);
            principalPart.setBorderColor(Color.WHITE);
            principalPart.setPadding(7f);
            principalPart.setHorizontalAlignment(Element.ALIGN_CENTER);
            PdfPCell interestPart = new PdfPCell(new Phrase("INTEREST  " + CURRENCY.format(firstInterest), FONT_HEADER));
            interestPart.setBackgroundColor(PALE_GOLD);
            interestPart.setBorderColor(Color.WHITE);
            interestPart.setPadding(7f);
            interestPart.setHorizontalAlignment(Element.ALIGN_CENTER);
            breakdownBar.addCell(principalPart);
            breakdownBar.addCell(interestPart);
            document.add(breakdownBar);

            PdfPTable scheduleNote = new PdfPTable(1);
            scheduleNote.setWidthPercentage(100);
            scheduleNote.setSpacingBefore(5f);
            scheduleNote.setSpacingAfter(10f);
            PdfPCell scheduleNoteCell = new PdfPCell();
            scheduleNoteCell.setBackgroundColor(PALE_BLUE);
            scheduleNoteCell.setBorderColor(LINE);
            scheduleNoteCell.setPadding(7f);
            Paragraph scheduleExplanation = new Paragraph();
            scheduleExplanation.add(new Chunk("HOW TO READ THIS SCHEDULE  ", FONT_LEGAL_BOLD));
            scheduleExplanation.add(new Chunk("The principal and interest amounts are representative estimates. Interest accrues daily on the unpaid principal, so the actual split can vary with payment timing.", FONT_LEGAL));
            scheduleNoteCell.addElement(scheduleExplanation);
            scheduleNote.addCell(scheduleNoteCell);
            document.add(scheduleNote);

            addSectionBanner(document, "PAYMENT OVERVIEW");
            PdfPTable overviewTable = new PdfPTable(2);
            overviewTable.setWidthPercentage(100);
            overviewTable.setWidths(new float[]{50f, 50f});
            overviewTable.setSpacingAfter(6f);
            overviewTable.addCell(createMetricCell("NUMBER OF PAYMENTS", req.tenorMonths() + " monthly payments", PALE_BLUE));
            overviewTable.addCell(createMetricCell("REGULAR INSTALLMENT", CURRENCY.format(req.monthlyPayment()), PALE_TEAL));
            overviewTable.addCell(createMetricCell("FIRST PAYMENT DUE", firstPay, PALE_GOLD));
            overviewTable.addCell(createMetricCell("INTEREST METHOD", "365-day simple interest", PALE_BLUE));
            overviewTable.addCell(createMetricCell("TOTAL OF PAYMENTS", CURRENCY.format(req.totalOfPayments()), PALE_TEAL));
            overviewTable.addCell(createMetricCell("FINANCE CHARGE", CURRENCY.format(req.financeCharge()), PALE_GOLD));
            document.add(overviewTable);

            document.newPage();

            Paragraph p3Header = new Paragraph("CONTRACT TERMS, NOTICES & SIGNATURES (PAGE 3 OF 3)", FONT_SUBTITLE);
            p3Header.setAlignment(Element.ALIGN_CENTER);
            p3Header.setSpacingAfter(5f);
            document.add(p3Header);

            Paragraph termsIntro = new Paragraph("Read these terms together with the Truth-in-Lending disclosures on Page 1 and the payment schedule on Page 2.", FONT_BODY);
            termsIntro.setSpacingAfter(7f);
            document.add(termsIntro);

            PdfPTable contractSummary = new PdfPTable(2);
            contractSummary.setWidthPercentage(100);
            contractSummary.setWidths(new float[]{50f, 50f});
            contractSummary.setSpacingAfter(8f);
            contractSummary.addCell(createLabelValueCell("Buyer(s):", req.primaryBuyerName() + (req.coBuyerName() != null ? " / " + req.coBuyerName() : "")));
            contractSummary.addCell(createLabelValueCell("Creditor / Seller:", req.dealerName()));
            contractSummary.addCell(createLabelValueCell("Vehicle:", req.vehicleDescription()));
            contractSummary.addCell(createLabelValueCell("VIN:", req.vin()));
            document.add(contractSummary);

            addSectionBanner(document, "TERMS AND CONDITIONS");
            PdfPTable tcTable = new PdfPTable(1);
            tcTable.setWidthPercentage(100);
            tcTable.setSpacingAfter(8f);
            addLegalClause(tcTable, "1. PROMISE TO PAY & SIMPLE INTEREST",
                    "You promise to pay the Total Amount Financed plus Finance Charge at the Annual Percentage Rate disclosed on Page 1 until paid in full. Finance charges accrue daily on the unpaid principal balance under a 365-day simple interest year.", false);
            addLegalClause(tcTable, "2. COLLATERAL & COMPREHENSIVE INSURANCE",
                    "You grant Creditor a first-priority purchase-money security interest in the Vehicle and any proceeds. You agree to maintain continuous collision and comprehensive physical damage insurance naming Creditor as sole Loss Payee with a maximum deductible of $1,000. Failure to maintain required insurance constitutes default, entitling Creditor to obtain collateral protection insurance (forced-place) at your expense.", true);
            addLegalClause(tcTable, "3. DEFAULT, ACCELERATION & REPOSSESSION",
                    "You will be in default if: (a) you fail to make any payment when due; (b) you file bankruptcy or become insolvent; (c) you provide materially false credit or financial information; or (d) the vehicle is seized, confiscated, or placed at risk of forfeiture. Upon default, Creditor may accelerate the entire unpaid balance and take immediate possession of the Vehicle as permitted by applicable state law without prior judicial demand.", false);
            addLegalClause(tcTable, "4. WARRANTIES & AS-IS EXCLUSION",
                    "Unless Seller executes a separate written warranty or service contract, Seller disclaims all warranties, express or implied, including merchantability or fitness for a particular purpose. This does not affect manufacturer warranties in force.", true);
            addLegalClause(tcTable, "5. BINDING ARBITRATION & CLASS ACTION WAIVER",
                    "Any dispute, claim, or controversy arising out of this Contract shall be resolved via binding individual arbitration administered by the American Arbitration Association (AAA) under its Consumer Arbitration Rules. YOU EXPRESSLY WAIVE ANY RIGHT TO COMMENCE, JOIN, OR PARTICIPATE AS A CLASS REPRESENTATIVE OR CLASS MEMBER IN ANY CLASS-WIDE ARBITRATION OR COURT PROCEEDING.", false);
            document.add(tcTable);

            PdfPTable finalNotice = new PdfPTable(1);
            finalNotice.setWidthPercentage(100);
            PdfPCell noticeCell = new PdfPCell();
            noticeCell.setBackgroundColor(PALE_GOLD);
            noticeCell.setBorderColor(GOLD);
            noticeCell.setPadding(7f);
            Paragraph buyerNotice = new Paragraph();
            buyerNotice.add(new Chunk("NOTICE TO THE BUYER  ", FONT_LEGAL_BOLD));
            buyerNotice.add(new Chunk("1. Do not sign this contract before you read it or if it contains any blank spaces. 2. You are entitled to an exact copy of the contract you sign. 3. Under the law you have the right to pay off in advance the full amount due and obtain a partial refund of the finance charge under simple interest calculations.", FONT_LEGAL));
            noticeCell.addElement(buyerNotice);
            finalNotice.addCell(noticeCell);
            document.add(finalNotice);

            addSectionBanner(document, "SIGNATURES & ACCEPTANCE");
            PdfPTable closingSignTable = new PdfPTable(2);
            closingSignTable.setWidthPercentage(100);
            closingSignTable.setWidths(new float[]{50f, 50f});
            closingSignTable.setKeepTogether(true);
            closingSignTable.setSplitRows(false);
            closingSignTable.addCell(createSignatureCell("BUYER ACKNOWLEDGEMENT & ACCEPTANCE", req.primaryBuyerName(), req.primarySignatureId(), req.primarySignatureTimestamp(), req.primarySignatureIp()));
            if (coBuyerCount == 0) closingSignTable.addCell(createSignatureCell("CO-BUYER ACKNOWLEDGEMENT", null, null, null, null));
            for (int i = 0; i < coBuyerCount; i++) {
                var coBuyer = coBuyers.get(i);
                closingSignTable.addCell(createSignatureCell("CO-BUYER " + (i + 1) + " ACKNOWLEDGEMENT & ACCEPTANCE", coBuyer.signerName(), coBuyer.auditId(), coBuyer.timestamp(), coBuyer.ipAddress()));
            }
            closingSignTable.addCell(createSignatureCell("SELLER / CREDITOR ACCEPTANCE", req.dealerName(), req.dealerSignatureId(), req.dealerSignatureTimestamp(), req.dealerSignatureIp() == null ? "SYSTEM_AUTOMATED" : req.dealerSignatureIp()));
            if (coBuyerCount == 0 || (coBuyerCount + 2) % 2 != 0) closingSignTable.addCell(createSignatureFillerCell());
            closingSignTable.completeRow();
            document.add(closingSignTable);

            document.close();
            return out.toByteArray();
        } catch (DocumentException e) {
            throw new RuntimeException("Failed to render TILA Contract PDF", e);
        }
    }

    private PdfPCell createTilaCell(String header, String description, String value, Color background) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.BOX);
        cell.setBorderWidth(1f);
        cell.setBorderColor(TEAL);
        cell.setBackgroundColor(background);
        cell.setPadding(7f);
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
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColor(LINE);
        cell.setPadding(3.5f);
        Paragraph p = new Paragraph();
        p.add(new Chunk(label + " ", FONT_BODY_BOLD));
        p.add(new Chunk(value != null ? value : "N/A", FONT_BODY));
        cell.addElement(p);
        return cell;
    }

    private PdfPCell createMetricCell(String label, String value, Color background) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(background);
        cell.setBorderColor(LINE);
        cell.setPadding(8f);
        Paragraph labelParagraph = new Paragraph(label, FONT_HEADER);
        labelParagraph.setSpacingAfter(3f);
        cell.addElement(labelParagraph);
        cell.addElement(new Paragraph(value, FONT_VALUE_LARGE));
        return cell;
    }

    private void addItemRow(PdfPTable table, String description, BigDecimal amount, boolean bold) {
        boolean totalRow = description.contains("TOTAL AMOUNT FINANCED");
        Color rowFill = totalRow ? PALE_TEAL : table.size() % 2 == 0 ? Color.WHITE : PALE_BLUE;
        PdfPCell descCell = new PdfPCell(new Phrase(description, bold ? FONT_BODY_BOLD : FONT_BODY));
        descCell.setPadding(3.5f);
        descCell.setBorder(Rectangle.BOTTOM);
        descCell.setBorderColor(LINE);
        descCell.setBackgroundColor(rowFill);

        PdfPCell valCell = new PdfPCell(new Phrase(CURRENCY.format(amount), bold ? FONT_BODY_BOLD : FONT_BODY));
        valCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        valCell.setPadding(3.5f);
        valCell.setBorder(Rectangle.BOTTOM);
        valCell.setBorderColor(LINE);
        valCell.setBackgroundColor(rowFill);

        table.addCell(descCell);
        table.addCell(valCell);
    }

    private void addAmortHeader(PdfPTable table, String title) {
        PdfPCell cell = new PdfPCell(new Phrase(title, FONT_TABLE_HEADER));
        cell.setBackgroundColor(NAVY);
        cell.setBorderColor(TEAL);
        cell.setPadding(4f);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setBorder(Rectangle.BOX);
        cell.setBorderColor(TEAL);
        table.addCell(cell);
    }

    private void addAmortRow(PdfPTable table, String col1, String col2, String col3, String col4, String col5) {
        Color fill = col1.startsWith("5 - ") ? PALE_TEAL : Color.WHITE;
        table.addCell(createAmortCell(col1, Element.ALIGN_CENTER, fill));
        table.addCell(createAmortCell(col2, Element.ALIGN_CENTER, fill));
        table.addCell(createAmortCell(col3, Element.ALIGN_RIGHT, fill));
        table.addCell(createAmortCell(col4, Element.ALIGN_RIGHT, fill));
        table.addCell(createAmortCell(col5, Element.ALIGN_RIGHT, fill));
    }

    private PdfPCell createAmortCell(String text, int alignment, Color background) {
        PdfPCell cell = new PdfPCell(new Phrase(text, FONT_BODY));
        cell.setBackgroundColor(background);
        cell.setPadding(3.5f);
        cell.setHorizontalAlignment(alignment);
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColor(LINE);
        return cell;
    }

    private void addSectionBanner(Document document, String title) throws DocumentException {
        PdfPTable banner = new PdfPTable(1);
        banner.setWidthPercentage(100);
        banner.setSpacingBefore(3f);
        banner.setSpacingAfter(5f);
        PdfPCell cell = new PdfPCell(new Phrase(title, FONT_SECTION));
        cell.setBackgroundColor(NAVY);
        cell.setBorderColor(TEAL);
        cell.setPadding(5f);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        banner.addCell(cell);
        document.add(banner);
    }

    private void addLegalClause(PdfPTable table, String title, String body, boolean shaded) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.BOX);
        cell.setBorderColor(LINE);
        cell.setPadding(6f);
        cell.setBackgroundColor(shaded ? PALE_BLUE : Color.WHITE);
        Paragraph paragraph = new Paragraph();
        paragraph.setLeading(9f);
        paragraph.add(new Chunk(title + ":  ", FONT_LEGAL_BOLD));
        paragraph.add(new Chunk(body, FONT_LEGAL));
        cell.addElement(paragraph);
        table.addCell(cell);
    }

    private static class ContractFooter extends PdfPageEventHelper {
        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte canvas = writer.getDirectContent();
            canvas.saveState();
            canvas.setColorStroke(LINE);
            canvas.setLineWidth(0.5f);
            canvas.moveTo(document.left(), 21f);
            canvas.lineTo(document.right(), 21f);
            canvas.stroke();
            ColumnText.showTextAligned(canvas, Element.ALIGN_CENTER,
                    new Phrase("AUTO-LOS FINANCIAL SERVICES  |  PAGE " + writer.getPageNumber() + " OF 3", FONT_FOOTER),
                    (document.left() + document.right()) / 2f, 10f, 0f);
            canvas.restoreState();
        }
    }

    private PdfPCell createSignatureCell(String title, String signerName, String sigId, String timestamp, String ip) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.BOX);
        cell.setBorderWidth(0.8f);
        cell.setBorderColor(LINE);
        cell.setPadding(6f);

        if (signerName == null || signerName.isBlank()) {
            cell.addElement(new Paragraph(title + " (N/A)", FONT_HEADER));
            return cell;
        }

        cell.addElement(new Paragraph(title, FONT_HEADER));

        if (sigId != null && !sigId.isBlank() && timestamp != null && !timestamp.isBlank()
                && !"PENDING_EXECUTION".equals(timestamp)) {
            cell.setBackgroundColor(PALE_TEAL);
            cell.addElement(new Paragraph("[DIGITALLY SIGNED]", FONT_STATUS_SIGNED));
            cell.addElement(new Paragraph("Signer: " + signerName, FONT_BODY));
            cell.addElement(new Paragraph("Audit ID: " + sigId, FONT_AUDIT));
            cell.addElement(new Paragraph("Timestamp: " + timestamp, FONT_AUDIT));
            cell.addElement(new Paragraph("IP Address: " + (ip != null ? ip : "SYSTEM_AUTOMATED"), FONT_AUDIT));
        } else {
            String awaitingText = title.contains("SELLER") ? "[AWAITING SELLER SIGNATURE]" : "[AWAITING BUYER SIGNATURE]";
            cell.setBackgroundColor(PALE_GOLD);
            cell.addElement(new Paragraph(awaitingText, FONT_STATUS_PENDING));
            cell.addElement(new Paragraph("\nX ____________________________________", FONT_BODY_BOLD));
            cell.addElement(new Paragraph(signerName + " (Pending Signature)", FONT_DISCLOSURE));
        }

        return cell;
    }

    private PdfPCell createSignatureFillerCell() {
        PdfPCell cell = new PdfPCell(new Phrase(" "));
        cell.setBorder(Rectangle.BOX);
        cell.setBorderWidth(0.8f);
        cell.setBorderColor(LINE);
        cell.setBackgroundColor(PALE_BLUE);
        return cell;
    }

    private List<com.autolos.contracts.dto.TilaSignerSignature> getCoBuyers(TilaContractRequest req) {
        if (req.coBuyerSignatures() != null && !req.coBuyerSignatures().isEmpty()) return req.coBuyerSignatures();
        if (req.coBuyerName() == null || req.coBuyerName().isBlank()) return List.of();
        String[] names = req.coBuyerName().split("\\s*/\\s*");
        return java.util.stream.IntStream.range(0, names.length)
            .mapToObj(index -> new com.autolos.contracts.dto.TilaSignerSignature(names[index],
                index == 0 ? req.coBuyerSignatureId() : null,
                index == 0 ? req.coBuyerSignatureTimestamp() : null,
                index == 0 ? req.coBuyerSignatureIp() : null)).toList();
    }

}
