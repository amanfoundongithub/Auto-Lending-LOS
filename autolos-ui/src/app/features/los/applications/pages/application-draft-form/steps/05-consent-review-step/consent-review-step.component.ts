import { CurrencyPipe } from '@angular/common';
import { Component, input } from '@angular/core';
import { FormGroup, ReactiveFormsModule } from '@angular/forms';
import { DealRecord } from '../../../../../../../shared/models/application.model';
import { DealerDocument } from '../../../../../../../shared/models/dealer.model';

export interface VehicleSummary {
  year: number;
  manufacturer: string;
  model: string;
}

@Component({
  selector: 'app-consent-review-step',
  standalone: true,
  imports: [ReactiveFormsModule, CurrencyPipe],
  templateUrl: './consent-review-step.component.html',
  styleUrl: './consent-review-step.component.scss',
})
export class ConsentReviewStepComponent {
  /** Parent's form.controls.consentRecord FormGroup */
  readonly consentGroup = input.required<FormGroup>();

  /** Read-only summary inputs for the review strip */
  readonly selectedDealer = input<DealerDocument | null>(null);
  readonly dealerId = input<string>('');
  readonly branchCode = input<string>('');
  readonly primaryApplicantName = input<string>('Not entered yet');
  readonly coApplicantCount = input<number>(0);
  readonly vehicle = input.required<VehicleSummary>();
  readonly scenarioCount = input<number>(0);
  readonly selectedScenario = input<DealRecord | null>(null);

  estimatedLoanAmount(scenario: DealRecord | null): number {
    if (!scenario) return 0;
    const price = Number(scenario.vehicleSellingPrice || 0);
    const down = Number(scenario.cashDownPayment || 0);
    const doc = Number(scenario.documentationFee || 0);
    const tax = Number(scenario.registrationAndTaxFee || 0);
    return Math.max(0, price - down + doc + tax);
  }
}
