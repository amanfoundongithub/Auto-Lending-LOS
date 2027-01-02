import { CurrencyPipe } from '@angular/common';
import {
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  FormArray,
  FormBuilder,
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import {
  catchError,
  debounceTime,
  distinctUntilChanged,
  of,
  switchMap,
  tap,
} from 'rxjs';
import { AuthService } from '../../../../../core/auth/auth.service';
import {
  ApplicantRecord,
  DealRecord,
  NewApplicationRequest,
  UpdateApplicationRequest,
  VehicleCondition,
} from '../../../../../shared/models/application.model';
import { DealerDocument } from '../../../../../shared/models/dealer.model';
import { DealerService } from '../../../../internal/dealers/dealer.service';
import { ApplicationService } from '../../application.service';

export interface WizardStep {
  id: number;
  label: string;
}

export interface RooftopOption {
  code: string;
  label: string;
}

@Component({
  selector: 'app-application-draft-form',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, CurrencyPipe],
  templateUrl: './application-draft-form.component.html',
  styleUrl: './application-draft-form.component.scss',
})
export class ApplicationDraftFormComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly auth = inject(AuthService);
  private readonly applicationService = inject(ApplicationService);
  private readonly dealerService = inject(DealerService);
  private readonly destroyRef = inject(DestroyRef);

  readonly steps: WizardStep[] = [
    { id: 1, label: '1. Dealer' },
    { id: 2, label: '2. Applicant' },
    { id: 3, label: '3. Vehicle' },
    { id: 4, label: '4. Deal Structure' },
    { id: 5, label: '5. Consent & Review' },
  ];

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

  // Wizard State
  readonly currentStep = signal<number>(1);
  readonly maxReachedStep = signal<number>(1);
  readonly activeScenarioIndex = signal<number>(0);
  readonly expandedPrimary = signal<boolean>(true);
  readonly expandedCoApplicants = signal<Set<number>>(new Set([0]));

  // Dealer Autocomplete & Rooftop State
  readonly dealerSearchControl = new FormControl('', { nonNullable: true });
  readonly dealerResults = signal<DealerDocument[]>([]);
  readonly dealerSearching = signal<boolean>(false);
  readonly showDealerDropdown = signal<boolean>(false);
  readonly selectedDealer = signal<DealerDocument | null>(null);

  readonly availableRooftops = computed<RooftopOption[]>(() => {
    const dealer = this.selectedDealer() as Record<string, any> | null;
    if (!dealer) return [];

    const rawList: any[] =
      (Array.isArray(dealer['rooftops']) && dealer['rooftops']) ||
      (Array.isArray(dealer['branches']) && dealer['branches']) ||
      [];

    return rawList
      .map((r) => {
        const code = String(
          r?.rooftopId ??
          r?.branchCode ??
          r?.rooftopCode ??
          r?.code ??
          r?.id ??
          ''
        ).trim();
        if (!code) return null;
        const name = String(r?.name ?? r?.rooftopName ?? r?.city ?? '').trim();
        return {
          code,
          label: name ? `${code} — ${name}` : code,
        };
      })
      .filter((opt): opt is RooftopOption => opt !== null);
  });

  // Page State
  readonly applicationId = signal<string | null>(null);
  readonly isEditMode = signal(false);
  readonly loading = signal(false);
  readonly submitting = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    dealer: this.fb.nonNullable.group({
      dealerId: ['', [Validators.required]],
      branchCode: ['', [Validators.required]],
      channel: ['DEALER_PORTAL', [Validators.required]],
      salesPersonId: ['', [Validators.required]],
    }),
    primaryApplicant: this.createApplicantGroup(),
    coApplicants: this.fb.array<FormGroup>([]),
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
    dealStructure: this.fb.array<FormGroup>([
      this.createDealGroup('SCENARIO-1', true),
    ]),
    consentRecord: this.fb.nonNullable.group({
      creditPullConsentGranted: [true],
      eSignConsentGranted: [true],
    }),
  });

  get coApplicants(): FormArray<FormGroup> {
    return this.form.controls.coApplicants;
  }

  get dealStructure(): FormArray<FormGroup> {
    return this.form.controls.dealStructure;
  }

  readonly primaryDisplayName = computed(() => {
    const p = this.form.controls.primaryApplicant.getRawValue();
    const full = `${p.firstName || ''} ${p.lastName || ''}`.trim();
    return full || 'Not entered yet';
  });

  ngOnInit(): void {
    const user = this.auth.currentUser();
    if (user?.userId) {
      this.form.controls.dealer.controls.salesPersonId.setValue(user.userId);
    }

    this.setupDealerSearch();

    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.applicationId.set(id);
      this.isEditMode.set(true);
      this.maxReachedStep.set(5);
      this.loadDraft(id);
    }
  }

  // ---------------------------------------------------------------------------
  // Dealer Search & Selection
  // ---------------------------------------------------------------------------

  private setupDealerSearch(): void {
    this.dealerSearchControl.valueChanges
      .pipe(
        debounceTime(300),
        distinctUntilChanged(),
        tap((query) => {
          const trimmed = query.trim();
          if (!trimmed) {
            this.dealerResults.set([]);
            this.showDealerDropdown.set(false);
            this.dealerSearching.set(false);
          } else {
            this.dealerSearching.set(true);
            this.showDealerDropdown.set(true);
          }
        }),
        switchMap((query) => {
          const trimmed = query.trim();
          if (!trimmed) return of([]);
          return this.dealerService.search(trimmed).pipe(
            catchError(() => of([]))
          );
        }),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe((results) => {
        this.dealerSearching.set(false);
        this.dealerResults.set(results ?? []);
      });
  }

  onDealerSearchFocus(): void {
    if (
      this.dealerSearchControl.value.trim().length > 0 &&
      !this.selectedDealer()
    ) {
      this.showDealerDropdown.set(true);
    }
  }

  selectDealer(dealer: DealerDocument): void {
    this.selectedDealer.set(dealer);
    this.form.controls.dealer.controls.dealerId.setValue(dealer.id);
    this.showDealerDropdown.set(false);
    this.dealerResults.set([]);
    this.dealerSearchControl.setValue('', { emitEvent: false });

    const rooftops = this.availableRooftops();
    this.form.controls.dealer.controls.branchCode.setValue(
      rooftops.length > 0 ? rooftops[0].code : ''
    );
  }

  clearSelectedDealer(): void {
    this.selectedDealer.set(null);
    this.form.controls.dealer.controls.dealerId.setValue('');
    this.form.controls.dealer.controls.branchCode.setValue('');
    this.dealerSearchControl.setValue('', { emitEvent: false });
    this.dealerResults.set([]);
    this.showDealerDropdown.set(false);
  }

  closeDealerDropdownDelayed(): void {
    setTimeout(() => this.showDealerDropdown.set(false), 180);
  }

  // ---------------------------------------------------------------------------
  // Form Group Factories
  // ---------------------------------------------------------------------------

  private createApplicantGroup(): FormGroup {
    return this.fb.nonNullable.group({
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
        statedGrossMonthlyIncome: [
          6000,
          [Validators.required, Validators.min(0)],
        ],
        otherMonthlyIncome: [0, [Validators.min(0)]],
      }),
    });
  }

  private createDealGroup(scenarioId: string, selected: boolean): FormGroup {
    return this.fb.nonNullable.group({
      scenarioId: [scenarioId, [Validators.required]],
      selected: [selected],
      vehicleSellingPrice: [30000, [Validators.required, Validators.min(0)]],
      cashDownPayment: [3000, [Validators.required, Validators.min(0)]],
      requestedTermMonths: [
        60,
        [Validators.required, Validators.min(12), Validators.max(84)],
      ],
      dealerProposedApr: [7.49, [Validators.required, Validators.min(0)]],
      dealerMarkupBps: [100, [Validators.required, Validators.min(0)]],
      documentationFee: [495, [Validators.required, Validators.min(0)]],
      registrationAndTaxFee: [1800, [Validators.required, Validators.min(0)]],
    });
  }

  // ---------------------------------------------------------------------------
  // Stepper Navigation
  // ---------------------------------------------------------------------------

  goToStep(stepId: number): void {
    if (stepId <= this.maxReachedStep() || stepId < this.currentStep()) {
      this.errorMessage.set(null);
      this.currentStep.set(stepId);
    }
  }

  nextStep(): void {
    if (!this.validateCurrentStep()) {
      return;
    }

    this.errorMessage.set(null);
    const next = Math.min(this.currentStep() + 1, this.steps.length);
    this.currentStep.set(next);
    if (next > this.maxReachedStep()) {
      this.maxReachedStep.set(next);
    }
  }

  prevStep(): void {
    this.errorMessage.set(null);
    this.currentStep.set(Math.max(this.currentStep() - 1, 1));
  }

  private validateCurrentStep(): boolean {
    const step = this.currentStep();

    if (step === 1 && this.form.controls.dealer.invalid) {
      this.form.controls.dealer.markAllAsTouched();
      if (!this.selectedDealer()) {
        this.errorMessage.set('Please search and select a dealer to continue.');
      } else if (!this.form.controls.dealer.controls.branchCode.value) {
        this.errorMessage.set('Please select a rooftop for the chosen dealer.');
      } else {
        this.errorMessage.set('Please complete all required dealer fields.');
      }
      return false;
    }

    if (step === 2) {
      const primaryInvalid = this.form.controls.primaryApplicant.invalid;
      const coInvalid = this.coApplicants.invalid;
      if (primaryInvalid || coInvalid) {
        this.form.controls.primaryApplicant.markAllAsTouched();
        this.coApplicants.markAllAsTouched();
        if (primaryInvalid) this.expandedPrimary.set(true);
        this.errorMessage.set(
          'Please complete all required applicant and co-applicant fields.'
        );
        return false;
      }
    }

    if (step === 3 && this.form.controls.vehicle.invalid) {
      this.form.controls.vehicle.markAllAsTouched();
      this.errorMessage.set('Please complete all required vehicle fields.');
      return false;
    }

    if (step === 4 && this.dealStructure.invalid) {
      this.dealStructure.markAllAsTouched();
      this.errorMessage.set(
        'Please complete all required fields across your deal scenarios.'
      );
      return false;
    }

    return true;
  }

  // ---------------------------------------------------------------------------
  // Co-Applicants Actions
  // ---------------------------------------------------------------------------

  addCoApplicant(): void {
    const idx = this.coApplicants.length;
    this.coApplicants.push(this.createApplicantGroup());
    const next = new Set(this.expandedCoApplicants());
    next.add(idx);
    this.expandedCoApplicants.set(next);
  }

  removeCoApplicant(index: number): void {
    this.coApplicants.removeAt(index);
    const next = new Set<number>();
    this.expandedCoApplicants().forEach((i) => {
      if (i < index) next.add(i);
      if (i > index) next.add(i - 1);
    });
    this.expandedCoApplicants.set(next);
  }

  toggleCoApplicant(index: number): void {
    const next = new Set(this.expandedCoApplicants());
    if (next.has(index)) {
      next.delete(index);
    } else {
      next.add(index);
    }
    this.expandedCoApplicants.set(next);
  }

  isCoApplicantExpanded(index: number): boolean {
    return this.expandedCoApplicants().has(index);
  }

  coApplicantName(index: number): string {
    const val = this.coApplicants.at(index)?.getRawValue();
    if (!val) return '';
    return `${val.firstName || ''} ${val.lastName || ''}`.trim();
  }

  // ---------------------------------------------------------------------------
  // Deal Structure Scenario Actions
  // ---------------------------------------------------------------------------

  addScenario(): void {
    const nextNumber = this.dealStructure.length + 1;
    const scenarioId = `SCENARIO-${nextNumber}`;
    this.dealStructure.push(this.createDealGroup(scenarioId, false));
    this.activeScenarioIndex.set(this.dealStructure.length - 1);
  }

  selectScenarioTab(index: number): void {
    this.activeScenarioIndex.set(index);
  }

  setSelectedScenario(index: number): void {
    this.dealStructure.controls.forEach((ctrl, i) => {
      ctrl.get('selected')?.setValue(i === index, { emitEvent: false });
    });
  }

  removeScenario(index: number): void {
    if (this.dealStructure.length <= 1) return;

    const wasSelected = Boolean(
      this.dealStructure.at(index).get('selected')?.value
    );
    this.dealStructure.removeAt(index);

    if (wasSelected) {
      this.setSelectedScenario(0);
    }

    const active = this.activeScenarioIndex();
    if (active >= this.dealStructure.length) {
      this.activeScenarioIndex.set(this.dealStructure.length - 1);
    }
  }

  get selectedScenario(): DealRecord | null {
    const list = this.dealStructure.getRawValue() as DealRecord[];
    return list.find((s) => s.selected) ?? list[0] ?? null;
  }

  estimatedLoanAmount(scenario: DealRecord | null): number {
    if (!scenario) return 0;
    const price = Number(scenario.vehicleSellingPrice || 0);
    const down = Number(scenario.cashDownPayment || 0);
    const doc = Number(scenario.documentationFee || 0);
    const tax = Number(scenario.registrationAndTaxFee || 0);
    return Math.max(0, price - down + doc + tax);
  }

  // ---------------------------------------------------------------------------
  // Load & Submit
  // ---------------------------------------------------------------------------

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
            monthlyHousingExpense:
              app.primaryApplicant?.monthlyHousingExpense ?? 0,
            employment: {
              employerName: app.primaryApplicant?.employerName ?? '',
              monthsOnJob: app.primaryApplicant?.employmentDurationMonths ?? 0,
              statedGrossMonthlyIncome:
                app.primaryApplicant?.monthlyGrossIncome ?? 0,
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
        });

        if (this.dealStructure.length > 0 && app.dealStructure) {
          this.dealStructure.at(0).patchValue({
            vehicleSellingPrice: app.vehicle?.purchasePrice ?? 0,
            cashDownPayment: app.dealStructure.downPayment ?? 0,
            requestedTermMonths: app.dealStructure.tenorMonths ?? 60,
          });
        }

        if (app.dealerId) {
          this.dealerService
            .search(app.dealerId)
            .pipe(catchError(() => of([])))
            .subscribe((matches) => {
              const exact = matches.find((d) => d.id === app.dealerId);
              if (exact) {
                this.selectedDealer.set(exact);
                const rooftops = this.availableRooftops();
                if (
                  rooftops.length > 0 &&
                  !this.form.controls.dealer.controls.branchCode.value
                ) {
                  this.form.controls.dealer.controls.branchCode.setValue(
                    rooftops[0].code
                  );
                }
              }
            });
        }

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

  private mapApplicant(raw: any): ApplicantRecord {
    return {
      firstName: (raw.firstName || '').trim(),
      lastName: (raw.lastName || '').trim(),
      dateOfBirth: raw.dateOfBirth,
      taxIdentifier: (raw.taxIdentifier || '').trim(),
      email: (raw.email || '').trim(),
      mobileNumber: (raw.mobileNumber || '').trim(),
      monthlyHousingExpense: Number(raw.monthlyHousingExpense || 0),
      currentAddress: {
        addressLine1: (raw.currentAddress?.addressLine1 || '').trim(),
        addressLine2: (raw.currentAddress?.addressLine2 || '').trim() || null,
        city: (raw.currentAddress?.city || '').trim(),
        state: (raw.currentAddress?.state || '').trim(),
        country: (raw.currentAddress?.country || 'US').trim(),
        postalCode: (raw.currentAddress?.postalCode || '').trim(),
      },
      employment: {
        employmentStatus: raw.employment?.employmentStatus || 'FULL_TIME',
        employerName: (raw.employment?.employerName || '').trim(),
        employerPhone: (raw.employment?.employerPhone || '').trim(),
        designation: (raw.employment?.designation || '').trim(),
        monthsOnJob: Number(raw.employment?.monthsOnJob || 0),
        statedGrossMonthlyIncome: Number(
          raw.employment?.statedGrossMonthlyIncome || 0
        ),
        otherMonthlyIncome: Number(raw.employment?.otherMonthlyIncome || 0),
      },
    };
  }

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.errorMessage.set(
        'Please review all steps and complete required fields before saving.'
      );
      return;
    }

    const raw = this.form.getRawValue();
    const user = this.auth.currentUser();

    const deals: DealRecord[] = this.dealStructure
      .getRawValue()
      .map((d: any) => ({
        scenarioId: (d.scenarioId || '').trim(),
        selected: Boolean(d.selected),
        vehicleSellingPrice: Number(d.vehicleSellingPrice || 0),
        cashDownPayment: Number(d.cashDownPayment || 0),
        requestedTermMonths: Number(d.requestedTermMonths || 60),
        dealerProposedApr: Number(d.dealerProposedApr || 0),
        dealerMarkupBps: Number(d.dealerMarkupBps || 0),
        documentationFee: Number(d.documentationFee || 0),
        registrationAndTaxFee: Number(d.registrationAndTaxFee || 0),
        tradeInDetails: null,
        ancillaryProductRecords: [],
      }));

    if (!deals.some((d) => d.selected) && deals.length > 0) {
      deals[0].selected = true;
    }

    const payload: NewApplicationRequest = {
      dealer: {
        dealerId: raw.dealer.dealerId.trim(),
        branchCode: raw.dealer.branchCode.trim(),
        channel: raw.dealer.channel,
        salesPersonId: raw.dealer.salesPersonId.trim(),
      },
      primaryApplicant: this.mapApplicant(raw.primaryApplicant),
      coApplicants: this.coApplicants
        .getRawValue()
        .map((c) => this.mapApplicant(c)),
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
      dealStructure: deals,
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
      ? this.applicationService.patchDraft(
        id,
        payload as UpdateApplicationRequest
      )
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
