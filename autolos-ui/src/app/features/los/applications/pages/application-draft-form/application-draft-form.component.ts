import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../../../../../core/auth/auth.service';
import {
  NewApplicationRequest,
  UpdateApplicationRequest,
  VehicleCondition,
} from '../../../../../shared/models/application.model';
import { SectionCardComponent } from '../../../../../shared/ui/section-card/section-card.component';
import { ApplicationService } from '../../application.service';

@Component({
  selector: 'app-application-draft-form',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, SectionCardComponent],
  templateUrl: './application-draft-form.component.html',
  styleUrl: './application-draft-form.component.scss',
})
export class ApplicationDraftFormComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly auth = inject(AuthService);
  private readonly applicationService = inject(ApplicationService);

  readonly vehicleConditions: VehicleCondition[] = [
    'NEW',
    'USED',
    'CERTIFIED_PRE_OWNED',
  ];

  readonly channels = ['DEALER_PORTAL', 'IN_STORE', 'ONLINE', 'PHONE'];
  readonly employmentStatuses = [
    'FULL_TIME',
    'PART_TIME',
    'SELF_EMPLOYED',
    'CONTRACT',
    'RETIRED',
  ];

  readonly applicationId = signal<string | null>(null);
  readonly isEditMode = signal(false);
  readonly loading = signal(false);
  readonly submitting = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    dealer: this.fb.nonNullable.group({
      dealerId: ['', [Validators.required]],
      branchCode: ['MAIN', [Validators.required]],
      channel: ['DEALER_PORTAL', [Validators.required]],
      salesPersonId: ['', [Validators.required]],
    }),
    primaryApplicant: this.fb.nonNullable.group({
      firstName: ['', [Validators.required]],
      lastName: ['', [Validators.required]],
      dateOfBirth: ['', [Validators.required]],
      taxIdentifier: ['', [Validators.required]],
      email: ['', [Validators.required, Validators.email]],
      mobileNumber: ['', [Validators.required]],
      monthlyHousingExpense: [1500, [Validators.required, Validators.min(0)]],
      currentAddress: this.fb.nonNullable.group({
        addressLine1: ['', [Validators.required]],
        addressLine2: [''],
        city: ['', [Validators.required]],
        state: ['', [Validators.required]],
        country: ['US', [Validators.required]],
        postalCode: ['', [Validators.required]],
      }),
      employment: this.fb.nonNullable.group({
        employmentStatus: ['FULL_TIME', [Validators.required]],
        employerName: ['', [Validators.required]],
        employerPhone: [''],
        designation: [''],
        monthsOnJob: [24, [Validators.required, Validators.min(0)]],
        statedGrossMonthlyIncome: [6000, [Validators.required, Validators.min(0)]],
        otherMonthlyIncome: [0, [Validators.min(0)]],
      }),
    }),
    vehicle: this.fb.nonNullable.group({
      condition: ['USED' as VehicleCondition, [Validators.required]],
      vehicleIdentifier: ['', [Validators.required]],
      year: [2024, [Validators.required, Validators.min(1900)]],
      manufacturer: ['', [Validators.required]],
      model: ['', [Validators.required]],
      trim: [''],
      odometerReading: [15000, [Validators.required, Validators.min(0)]],
      exteriorColor: [''],
      msrp: [32000, [Validators.required, Validators.min(0)]],
    }),
    deal: this.fb.nonNullable.group({
      scenarioId: ['SCENARIO-1', [Validators.required]],
      vehicleSellingPrice: [30000, [Validators.required, Validators.min(0)]],
      cashDownPayment: [3000, [Validators.required, Validators.min(0)]],
      requestedTermMonths: [60, [Validators.required, Validators.min(12), Validators.max(84)]],
      dealerProposedApr: [7.49, [Validators.required, Validators.min(0)]],
      dealerMarkupBps: [100, [Validators.required, Validators.min(0)]],
      documentationFee: [495, [Validators.required, Validators.min(0)]],
      registrationAndTaxFee: [1800, [Validators.required, Validators.min(0)]],
    }),
    consentRecord: this.fb.nonNullable.group({
      creditPullConsentGranted: [true],
      eSignConsentGranted: [true],
    }),
  });

  ngOnInit(): void {
    const user = this.auth.currentUser();
    if (user?.userId) {
      this.form.controls.dealer.controls.salesPersonId.setValue(user.userId);
    }

    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.applicationId.set(id);
      this.isEditMode.set(true);
      this.loadDraft(id);
    }
  }

  private loadDraft(id: string): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    this.applicationService.getById(id).subscribe({
      next: (app) => {
        this.form.patchValue({
          dealer: {
            dealerId: app.dealerId ?? '',
          },
          primaryApplicant: {
            firstName: app.primaryApplicant?.firstName ?? '',
            lastName: app.primaryApplicant?.lastName ?? '',
            dateOfBirth: app.primaryApplicant?.dateOfBirth ?? '',
            taxIdentifier: app.primaryApplicant?.taxId ?? '',
            email: app.primaryApplicant?.email ?? '',
            mobileNumber: app.primaryApplicant?.phoneNumber ?? '',
            monthlyHousingExpense: app.primaryApplicant?.monthlyHousingExpense ?? 0,
            employment: {
              employerName: app.primaryApplicant?.employerName ?? '',
              monthsOnJob: app.primaryApplicant?.employmentDurationMonths ?? 0,
              statedGrossMonthlyIncome: app.primaryApplicant?.monthlyGrossIncome ?? 0,
            },
          },
          vehicle: {
            condition: app.vehicle?.condition ?? 'USED',
            vehicleIdentifier: app.vehicle?.vin ?? '',
            year: app.vehicle?.year ?? 2024,
            manufacturer: app.vehicle?.make ?? '',
            model: app.vehicle?.model ?? '',
            trim: app.vehicle?.trim ?? '',
            odometerReading: app.vehicle?.mileage ?? 0,
            msrp: app.vehicle?.purchasePrice ?? 0,
          },
          deal: {
            vehicleSellingPrice: app.vehicle?.purchasePrice ?? 0,
            cashDownPayment: app.dealStructure?.downPayment ?? 0,
            requestedTermMonths: app.dealStructure?.tenorMonths ?? 60,
          },
        });
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(
          err?.error?.message ||
          err?.error?.detail ||
          'Failed to load application draft.'
        );
      },
    });
  }

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.errorMessage.set('Please complete all required fields before saving.');
      return;
    }

    const raw = this.form.getRawValue();
    const user = this.auth.currentUser();

    const payload: NewApplicationRequest = {
      dealer: {
        dealerId: raw.dealer.dealerId.trim(),
        branchCode: raw.dealer.branchCode.trim(),
        channel: raw.dealer.channel,
        salesPersonId: raw.dealer.salesPersonId.trim(),
      },
      primaryApplicant: {
        firstName: raw.primaryApplicant.firstName.trim(),
        lastName: raw.primaryApplicant.lastName.trim(),
        dateOfBirth: raw.primaryApplicant.dateOfBirth,
        taxIdentifier: raw.primaryApplicant.taxIdentifier.trim(),
        email: raw.primaryApplicant.email.trim(),
        mobileNumber: raw.primaryApplicant.mobileNumber.trim(),
        monthlyHousingExpense: Number(raw.primaryApplicant.monthlyHousingExpense),
        currentAddress: {
          addressLine1: raw.primaryApplicant.currentAddress.addressLine1.trim(),
          addressLine2:
            raw.primaryApplicant.currentAddress.addressLine2.trim() || null,
          city: raw.primaryApplicant.currentAddress.city.trim(),
          state: raw.primaryApplicant.currentAddress.state.trim(),
          country: raw.primaryApplicant.currentAddress.country.trim(),
          postalCode: raw.primaryApplicant.currentAddress.postalCode.trim(),
        },
        employment: {
          employmentStatus: raw.primaryApplicant.employment.employmentStatus,
          employerName: raw.primaryApplicant.employment.employerName.trim(),
          employerPhone: raw.primaryApplicant.employment.employerPhone.trim(),
          designation: raw.primaryApplicant.employment.designation.trim(),
          monthsOnJob: Number(raw.primaryApplicant.employment.monthsOnJob),
          statedGrossMonthlyIncome: Number(
            raw.primaryApplicant.employment.statedGrossMonthlyIncome
          ),
          otherMonthlyIncome: Number(
            raw.primaryApplicant.employment.otherMonthlyIncome || 0
          ),
        },
      },
      coApplicants: [],
      vehicle: {
        condition: raw.vehicle.condition,
        vehicleIdentifier: raw.vehicle.vehicleIdentifier.trim(),
        year: Number(raw.vehicle.year),
        manufacturer: raw.vehicle.manufacturer.trim(),
        model: raw.vehicle.model.trim(),
        trim: raw.vehicle.trim.trim() || null,
        odometerReading: Number(raw.vehicle.odometerReading),
        exteriorColor: raw.vehicle.exteriorColor.trim() || null,
        msrp: Number(raw.vehicle.msrp),
      },
      dealStructure: [
        {
          scenarioId: raw.deal.scenarioId.trim(),
          selected: true,
          vehicleSellingPrice: Number(raw.deal.vehicleSellingPrice),
          cashDownPayment: Number(raw.deal.cashDownPayment),
          requestedTermMonths: Number(raw.deal.requestedTermMonths),
          dealerProposedApr: Number(raw.deal.dealerProposedApr),
          dealerMarkupBps: Number(raw.deal.dealerMarkupBps),
          documentationFee: Number(raw.deal.documentationFee),
          registrationAndTaxFee: Number(raw.deal.registrationAndTaxFee),
          tradeInDetails: null,
          ancillaryProductRecords: [],
        },
      ],
      consentRecord: {
        creditPullConsentGranted: raw.consentRecord.creditPullConsentGranted,
        eSignConsentGranted: raw.consentRecord.eSignConsentGranted,
        consentTimestamp: new Date().toISOString(),
        consentIpAddress: '127.0.0.1',
        consentRecordedBy: user?.email || user?.userId || 'internal-user',
      },
    };

    this.submitting.set(true);
    this.errorMessage.set(null);

    const id = this.applicationId();
    const request$ = id
      ? this.applicationService.patchDraft(id, payload as UpdateApplicationRequest)
      : this.applicationService.createDraft(payload);

    request$.subscribe({
      next: (saved) => {
        this.submitting.set(false);
        this.router.navigate(['/los/applications', saved.applicationId]);
      },
      error: (err) => {
        this.submitting.set(false);
        this.errorMessage.set(
          err?.error?.message ||
          err?.error?.detail ||
          `Failed to ${this.isEditMode() ? 'update' : 'create'} application draft.`
        );
      },
    });
  }
}
