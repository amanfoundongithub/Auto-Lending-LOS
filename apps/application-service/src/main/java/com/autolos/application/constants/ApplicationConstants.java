package com.autolos.application.constants;

import java.util.Objects;

public class ApplicationConstants {

    private ApplicationConstants() {
        throw new UnsupportedOperationException("This operation is not supported!");
    }

    public static final String FRAUD_AUTOMATIC_PENDING_STATUS = "PENDING_AUTO";
    public static final String FRAUD_MANUAL_PENDING_STATUS = "PENDING_MANUAL";

    public static boolean isPendingFraudStatus(String currentStatus) {
        return Objects.equals(currentStatus, FRAUD_AUTOMATIC_PENDING_STATUS) ||
               Objects.equals(currentStatus, FRAUD_MANUAL_PENDING_STATUS);
    }

}
