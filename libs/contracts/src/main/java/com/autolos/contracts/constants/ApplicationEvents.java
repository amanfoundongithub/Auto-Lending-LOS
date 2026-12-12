package com.autolos.contracts.constants;

public class ApplicationEvents {

    private ApplicationEvents() {
        throw new UnsupportedOperationException("This instantiation is not supported!");
    }

    public static final String APPLICATION_SUBMITTED_EVENT = "APPLICATION_SUBMITTED";
    public static final String APPLICATION_READY_FOR_CONTRACT_EVENT = "APPLICATION_READY_FOR_CONTRACT";

    public static final String FUNDING_REQUEST_EVENT = "FUNDING_REQUESTED";
}
