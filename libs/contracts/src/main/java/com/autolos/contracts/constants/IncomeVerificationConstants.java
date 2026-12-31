package com.autolos.contracts.constants;

public final class IncomeVerificationConstants {
    private IncomeVerificationConstants() {
        throw new UnsupportedOperationException("This method is not allowed!");
    }

    // Verification status for the income service
    public static final String VERIFICATION_STATUS_VARIANCE_AND_CASH_FLOW_RISK = "VARIANCE_AND_CASHFLOW_RISK";
    public static final String VERIFICATION_STATUS_ONLY_VARIANCE_RISK = "VARIANCE_EXCEEDED";
    public static final String VERIFICATION_STATUS_ONLY_CASH_FLOW_RISK = "CASH_FLOW_RISK";
    public static final String VERIFICATION_STATUS_COMPLETED = "INCOME_VERIFIED";


    // Disposition action naming for income service
    public static final String DISPOSITION_ACTION_MANUAL_REVIEW = "ROUTED_TO_MANUAL_REVIEW";
    public static final String DISPOSITION_ACTION_CLEARED = "CLEARED";

}
