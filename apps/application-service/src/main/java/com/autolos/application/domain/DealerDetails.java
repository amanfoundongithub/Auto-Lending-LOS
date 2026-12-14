package com.autolos.application.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class DealerDetails {

    private String dealerId;
    private String branchCode;

    private String dealerTierAtSubmission;

    private float maxMarkupBpsAtSubmission;
    private float reserveSplitPercentAtSubmission;

    private String salesPersonId;

    private String channel;

    private Instant capturedAt;

}
