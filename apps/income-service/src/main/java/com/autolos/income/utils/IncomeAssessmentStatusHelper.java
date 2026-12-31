package com.autolos.income.utils;

import com.autolos.contracts.constants.SystemActors;
import com.autolos.contracts.enums.IncomeAssessmentStatus;

public final class IncomeAssessmentStatusHelper {

    private IncomeAssessmentStatusHelper() {
        throw new UnsupportedOperationException("No support!");
    }

    public static IncomeAssessmentStatus getStatusBasedOnVarianceAndCashFlow(String actorId, boolean varianceExceeded, boolean hasCashflowWarnings) {
        if(SystemActors.isSystemActor(actorId)) {
            if(!varianceExceeded && !hasCashflowWarnings) {
                return IncomeAssessmentStatus.AUTO_VERIFIED;
            } else {
                return IncomeAssessmentStatus.REQUIRES_MANUAL_REVIEW;
            }
        } else {
            if(!varianceExceeded && !hasCashflowWarnings) {
                return IncomeAssessmentStatus.UW_VERIFIED;
            } else {
                return IncomeAssessmentStatus.REQUIRES_MANUAL_REVIEW;
            }
        }
    }

}
