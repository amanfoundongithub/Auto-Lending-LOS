package com.autolos.contracts.new_deal;

import java.time.Instant;

public record ConsentRecord(
    boolean creditPullConsentGranted,
    boolean eSignConsentGranted,
    Instant consentTimestamp,
    String consentIpAddress,
    String consentRecordedBy
) {}
