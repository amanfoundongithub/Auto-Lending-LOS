package com.autolos.contracts.constants;

public class SystemActors {

    private SystemActors() {
        throw new UnsupportedOperationException("This method is not supported!");
    }

    // OCR actor for the OCR related verifications
    public static final String OCR_SYSTEM_ACTOR = "SYSTEM_OCR";

    public static boolean isSystemActor(String userRole) {
        return OCR_SYSTEM_ACTOR.equals(userRole);
    }

}
