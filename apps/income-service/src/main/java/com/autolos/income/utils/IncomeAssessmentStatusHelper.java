package com.autolos.income.utils;

import com.autolos.contracts.constants.IncomeVerificationConstants;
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

    public static String getDispositionAction(IncomeAssessmentStatus status) {
        if(status.isManualDisposition()) {
            return IncomeVerificationConstants.DISPOSITION_ACTION_MANUAL_REVIEW;
        } else {
            return IncomeVerificationConstants.DISPOSITION_ACTION_CLEARED;
        }
    }

    public static String getVerificationStatus(IncomeAssessmentStatus status, boolean varianceExceeded, boolean hasCashflowWarnings) {
        if (status.isManualDisposition()) {
            if (varianceExceeded && hasCashflowWarnings) {
                 return IncomeVerificationConstants.VERIFICATION_STATUS_VARIANCE_AND_CASH_FLOW_RISK;
            } else if (varianceExceeded) {
                 return IncomeVerificationConstants.VERIFICATION_STATUS_ONLY_VARIANCE_RISK;
            } else {
                 return IncomeVerificationConstants.VERIFICATION_STATUS_ONLY_CASH_FLOW_RISK;
            }
        } else {
            return IncomeVerificationConstants.VERIFICATION_STATUS_COMPLETED;
        }
    }

}
