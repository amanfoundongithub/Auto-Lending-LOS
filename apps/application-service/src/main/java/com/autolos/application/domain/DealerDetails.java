package com.autolos.application.domain;

import lombok.*;

import java.time.Instant;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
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
