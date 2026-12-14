package com.autolos.application.validator.impl;

import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.domain.ApplicantDetails;
import com.autolos.application.domain.DealerOptionDetails;
import com.autolos.application.validator.SubmissionReadinessValidator;
import com.autolos.contracts.enums.VehicleCondition;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class SubmissionReadinessValidatorImpl implements SubmissionReadinessValidator {

    @Override
    public List<String> validate(ApplicationDocument application) {
        List<String> errors = new ArrayList<>();
        ApplicantDetails primary = application.getPrimaryApplicant();
        if (primary == null) {
            errors.add("Primary applicant is required");
        } else {
            validateApplicant(primary, "Primary applicant", errors);
        }
        if (application.getCoApplicants() != null) {
            for (int i = 0; i < application.getCoApplicants().size(); i++) {
                validateApplicant(application.getCoApplicants().get(i), "Co-applicant " + (i + 1), errors);
            }
        }
        if (application.getDealerDetails() == null || isBlank(application.getDealerDetails().getDealerId())) {
            errors.add("Dealer details are required");
        }
        if (application.getVehicleDetails() == null || isBlank(application.getVehicleDetails().getVin())
            || isBlank(application.getVehicleDetails().getManufacturer())
            || isBlank(application.getVehicleDetails().getModel())
            || application.getVehicleDetails().getYear() <= 0
            || !isVehicleCondition(application.getVehicleDetails().getCondition())) {
            errors.add("Vehicle details and VIN are required");
        }
        if (application.getConsentDetails() == null
            || !application.getConsentDetails().isCreditPullConsentGranted()
            || !application.getConsentDetails().isESignConsentGranted()) {
            errors.add("Credit pull and e-sign consent are required");
        }

        List<DealerOptionDetails> selected = application.getDealerOptions() == null
            ? List.of()
            : application.getDealerOptions().stream().filter(DealerOptionDetails::isSelected).toList();
        if (selected.size() != 1) {
            errors.add("Exactly one deal scenario must be selected");
        } else {
            DealerOptionDetails deal = selected.getFirst();
            if (deal.getNetAmountFinanced() == null || deal.getNetAmountFinanced().signum() <= 0) {
                errors.add("Selected deal must have a positive amount financed");
            }
            if (deal.getRequestedTermMonths() <= 0) errors.add("Selected deal term must be positive");
        }
        return errors;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private boolean isVehicleCondition(String value) {
        if (isBlank(value)) return false;
        try {
            VehicleCondition.valueOf(value.toUpperCase());
            return true;
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

    private void validateApplicant(ApplicantDetails applicant, String label, List<String> errors) {
        if (applicant == null) {
            errors.add(label + " details are required");
            return;
        }
        if (isBlank(applicant.getFirstName()) || isBlank(applicant.getLastName())) errors.add(label + " name is required");
        if (applicant.getDateOfBirth() == null) errors.add(label + " date of birth is required");
        if (isBlank(applicant.getTaxIdentifier())) errors.add(label + " tax identifier is required");
        if (isBlank(applicant.getEmail()) || isBlank(applicant.getMobileNumber())) errors.add(label + " email and phone are required");
        if (applicant.getEmployment() == null || applicant.getEmployment().getStatedGrossMonthlyIncome() == null
            || applicant.getEmployment().getStatedGrossMonthlyIncome().signum() <= 0) {
            errors.add(label + " monthly income is required");
        }
    }
}
