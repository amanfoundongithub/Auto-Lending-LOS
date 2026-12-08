package com.autolos.contracts.enums;

public enum TitlePerfectionStatus {
    PENDING,            // Paperwork in transit to state DMV (within 30-day window)
    PERFECTED,          // DMV confirmed 1st lien with official state title number
    DEFECT,             // DMV rejected submission (tax shortage, odometer, signature)
    OVERDUE,            // Exceeded 30-day statutory perfection window without proof
    BUYBACK_DEMANDED,   // Exceeded 60-day recourse hard deadline; dealer must repurchase loan
    RELEASED            // Loan paid in full; electronic lien released to borrower/state
}