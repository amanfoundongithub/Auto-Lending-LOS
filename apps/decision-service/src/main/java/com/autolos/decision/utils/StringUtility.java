package com.autolos.decision.utils;

public class StringUtility {

    private StringUtility() {
        throw new UnsupportedOperationException("This is not supported");
    }

    public static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

}
