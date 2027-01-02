import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import {
  FormArray,
  FormBuilder,
  FormGroup,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { RouterLink } from '@angular/router';
import {
  CoApplicantFraudInput,
  FraudAssessmentResponse,
  FraudEvaluateRequest,
} from '../../../../../shared/models/fraud.model';
import { FraudService } from '../../fraud.service';

@Component({
  selector: 'app-fraud-evaluate',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, DatePipe],
  templateUrl: './fraud-evaluate.component.html',
  styleUrl: './fraud-evaluate.component.scss',
})
export class FraudEvaluateComponent {
  private readonly fb = inject(FormBuilder);
  private readonly fraudService = inject(FraudService);

  readonly submittingMode = signal<'EVALUATE' | 'REVIEW' | null>(null);
  readonly errorMessage = signal<string | null>(null);
  readonly assessment = signal<FraudAssessmentResponse | null>(null);

  readonly form = this.fb.nonNullable.group({
    applicationId: ['', [Validators.required]],
    dealerId: ['', [Validators.required]],
    rooftopId: [''],
    primaryCustomerId: ['', [Validators.required]],
    primaryTaxId: ['', [Validators.required]],
    primaryEmail: [''],
    primaryPhone: [''],
    primaryPostalCode: [''],
    vin: ['', [Validators.required]],
    submittedBookValue: [null as number | null],
    factoryBaseBookValue: [null as number | null],
    requestedLoanAmount: [null as number | null],
    statedMonthlyIncome: [null as number | null],
    verifiedMonthlyIncome: [null as number | null],
    creditScore: [null as number | null],
    coApplicants: this.fb.array<FormGroup>([]),
  });

  get coApplicants(): FormArray<FormGroup> {
    return this.form.controls.coApplicants;
  }

  addCoApplicant(): void {
    this.coApplicants.push(
      this.fb.nonNullable.group({
        customerId: ['', [Validators.required]],
        taxId: ['', [Validators.required]],
        email: [''],
        phone: [''],
        postalCode: [''],
        statedMonthlyIncome: [null as number | null],
        verifiedMonthlyIncome: [null as number | null],
        creditScore: [null as number | null],
      })
    );
  }

  removeCoApplicant(index: number): void {
    this.coApplicants.removeAt(index);
  }

  run(mode: 'EVALUATE' | 'REVIEW'): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.errorMessage.set('Please fill in all required fields marked with *.');
      return;
    }

    const raw = this.form.getRawValue();
    const cleanStr = (v: string | null | undefined) => {
      const t = (v ?? '').trim();
      return t || undefined;
    };
    const cleanNum = (v: number | null | undefined) =>
      v === null || v === undefined || Number.isNaN(Number(v))
        ? undefined
        : Number(v);

    const coApplicants: CoApplicantFraudInput[] = this.coApplicants
      .getRawValue()
      .map((c: any) => ({
        customerId: String(c.customerId || '').trim(),
        taxId: String(c.taxId || '').trim(),
        email: cleanStr(c.email),
        phone: cleanStr(c.phone),
        postalCode: cleanStr(c.postalCode),
        statedMonthlyIncome: cleanNum(c.statedMonthlyIncome),
        verifiedMonthlyIncome: cleanNum(c.verifiedMonthlyIncome),
        creditScore: cleanNum(c.creditScore),
      }));

    const payload: FraudEvaluateRequest = {
      applicationId: raw.applicationId.trim(),
      dealerId: raw.dealerId.trim(),
      rooftopId: cleanStr(raw.rooftopId),
      primaryCustomerId: raw.primaryCustomerId.trim(),
      primaryTaxId: raw.primaryTaxId.trim(),
      primaryEmail: cleanStr(raw.primaryEmail),
      primaryPhone: cleanStr(raw.primaryPhone),
      primaryPostalCode: cleanStr(raw.primaryPostalCode),
      coApplicants: coApplicants.length > 0 ? coApplicants : undefined,
      vin: raw.vin.trim(),
      submittedBookValue: cleanNum(raw.submittedBookValue),
      factoryBaseBookValue: cleanNum(raw.factoryBaseBookValue),
      requestedLoanAmount: cleanNum(raw.requestedLoanAmount),
      statedMonthlyIncome: cleanNum(raw.statedMonthlyIncome),
      verifiedMonthlyIncome: cleanNum(raw.verifiedMonthlyIncome),
      creditScore: cleanNum(raw.creditScore),
    };

    this.submittingMode.set(mode);
    this.errorMessage.set(null);
    this.assessment.set(null);

    const request$ =
      mode === 'REVIEW'
        ? this.fraudService.requestReview(payload)
        : this.fraudService.evaluate(payload);

    request$.subscribe({
      next: (res) => {
        this.submittingMode.set(null);
        this.assessment.set(res);
      },
      error: (err) => {
        this.submittingMode.set(null);
        this.errorMessage.set(
          err?.error?.message ||
          err?.error?.detail ||
          `Failed to ${mode === 'REVIEW' ? 'request fraud review' : 'evaluate application'}.`
        );
      },
    });
  }

  resetForm(): void {
    this.form.reset();
    this.coApplicants.clear();
    this.assessment.set(null);
    this.errorMessage.set(null);
  }
}
