package com.autolos.contracts.constants;

public class CreditTiers {

    private CreditTiers() {
        throw new UnsupportedOperationException("This operation is not allowed!");
    }

    // Define credit tier classes
    public static String SUPER_PRIME_TIER = "SUPER_PRIME";
    public static String PRIME_TIER = "PRIME";
    public static String NEAR_PRIME_TIER = "NEAR_PRIME";
    public static String SUB_PRIME_TIER = "SUBPRIME";

    // Helper to get credit tier
    public static String getCreditTier(int score) {
        if (score >= 740) {
            return SUPER_PRIME_TIER;
        } else if (score >= 680) {
            return PRIME_TIER;
        } else if (score >= 620) {
            return NEAR_PRIME_TIER;
        }
        return SUB_PRIME_TIER;
    }


}
