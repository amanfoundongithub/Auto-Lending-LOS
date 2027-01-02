import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { concatMap, from, last, map, of, toArray } from 'rxjs';
import { DealerService } from '../../dealer.service';
import {SectionCardComponent} from '../../../../../shared/ui/section-card/section-card.component';
import {
  AddRooftopRequest,
  DEALER_VALIDATION, DealerDocument,
  DealerTier, OnboardDealerRequest,
  SettlementAccountType
} from '../../../../../shared/models/dealer.model';


type WizardStep = 1 | 2 | 3;

interface ResultModalState {
  type: 'success' | 'error';
  title: string;
  message: string;
  dealerId?: string;
}

@Component({
  selector: 'app-dealer-onboard',
  standalone: true,
  imports: [ReactiveFormsModule, SectionCardComponent],
  templateUrl: './dealer-onboard.component.html',
  styleUrl: './dealer-onboard.component.scss',
})
export class DealerOnboardComponent {
  private readonly fb = inject(FormBuilder);
  private readonly dealerService = inject(DealerService);

  readonly tiers: DealerTier[] = ['STANDARD', 'GOLD', 'PLATINUM', 'RESTRICTED'];
  readonly accountTypes: SettlementAccountType[] = [
    'CURRENT_ACCOUNT',
    'COMMERCIAL_CHECKING',
  ];

  readonly currentStep = signal<WizardStep>(1);
  readonly submitting = signal(false);
  readonly rooftopsList = signal<AddRooftopRequest[]>([]);
  readonly resultModal = signal<ResultModalState | null>(null);
  readonly snackbarMessage = signal<string | null>(null);

  private snackbarTimer: ReturnType<typeof setTimeout> | null = null;

  readonly businessForm = this.fb.nonNullable.group({
    legalBusinessName: ['', [Validators.required, Validators.maxLength(150)]],
    dbaName: ['', [Validators.required, Validators.maxLength(150)]],
    taxId: ['', [Validators.required, Validators.pattern(DEALER_VALIDATION.TAX_ID)]],
    dealerLicenseNumber: ['', [Validators.required, Validators.maxLength(40)]],
    licenseExpiryDate: ['', [Validators.required]],
    stateCode: ['', [Validators.required, Validators.pattern(DEALER_VALIDATION.STATE_CODE)]],
    dealerTier: ['STANDARD' as DealerTier],
  });

  readonly rooftopForm = this.fb.nonNullable.group({
    rooftopId: ['RT-01', [Validators.required, Validators.pattern(DEALER_VALIDATION.ROOFTOP_ID)]],
    name: ['', [Validators.required, Validators.maxLength(120)]],
    streetAddress: ['', [Validators.required, Validators.maxLength(200)]],
    city: ['', [Validators.required, Validators.maxLength(80)]],
    state: ['', [Validators.required, Validators.pattern(DEALER_VALIDATION.STATE_CODE)]],
    postalCode: ['', [Validators.required, Validators.pattern(DEALER_VALIDATION.POSTAL_CODE)]],
    phone: ['', [Validators.required, Validators.pattern(DEALER_VALIDATION.PHONE)]],
    generalManagerName: ['', [Validators.required, Validators.maxLength(100)]],
  });

  readonly settlementForm = this.fb.nonNullable.group({
    beneficiaryLegalName: ['', [Validators.required, Validators.maxLength(150)]],
    bankName: ['', [Validators.required, Validators.maxLength(100)]],
    accountType: ['CURRENT_ACCOUNT' as SettlementAccountType, [Validators.required]],
    rawAccountNumber: [
      '',
      [Validators.required, Validators.pattern(DEALER_VALIDATION.ACCOUNT_NUMBER)],
    ],
    routingOrIfscCode: [
      '',
      [Validators.required, Validators.pattern(DEALER_VALIDATION.ROUTING_OR_IFSC)],
    ],
  });

  goToStep(step: WizardStep): void {
    if (step === 2 && this.businessForm.invalid) {
      this.businessForm.markAllAsTouched();
      return;
    }
    if (step === 3 && this.rooftopsList().length === 0) {
      this.rooftopForm.markAllAsTouched();
      return;
    }
    this.currentStep.set(step);
  }

  nextFromBusiness(): void {
    if (this.businessForm.invalid) {
      this.businessForm.markAllAsTouched();
      return;
    }
    // Pre-fill beneficiary legal name if empty
    if (!this.settlementForm.controls.beneficiaryLegalName.value) {
      this.settlementForm.controls.beneficiaryLegalName.setValue(
        this.businessForm.controls.legalBusinessName.value
      );
    }
    this.currentStep.set(2);
  }

  addRooftopToList(): void {
    if (this.rooftopForm.invalid) {
      this.rooftopForm.markAllAsTouched();
      return;
    }

    const raw = this.rooftopForm.getRawValue();
    const rooftop: AddRooftopRequest = {
      ...raw,
      rooftopId: raw.rooftopId.trim().toUpperCase(),
      state: raw.state.trim().toUpperCase(),
    };

    const exists = this.rooftopsList().some((r) => r.rooftopId === rooftop.rooftopId);
    if (exists) {
      this.rooftopForm.controls.rooftopId.setErrors({ duplicate: true });
      return;
    }

    this.rooftopsList.update((list) => [...list, rooftop]);

    // Auto-suggest next rooftop ID (RT-02, RT-03...)
    const nextNum = String(this.rooftopsList().length + 1).padStart(2, '0');
    this.rooftopForm.reset({ rooftopId: `RT-${nextNum}` });
  }

  removeRooftop(rooftopId: string): void {
    this.rooftopsList.update((list) => list.filter((r) => r.rooftopId !== rooftopId));
  }

  nextFromRooftops(): void {
    if (this.rooftopsList().length === 0) {
      this.rooftopForm.markAllAsTouched();
      return;
    }
    this.currentStep.set(3);
  }

  onSubmit(): void {
    if (this.settlementForm.invalid || this.businessForm.invalid || this.rooftopsList().length === 0) {
      this.settlementForm.markAllAsTouched();
      return;
    }

    const [initialRooftop, ...extraRooftops] = this.rooftopsList();
    const payload: OnboardDealerRequest = {
      ...this.businessForm.getRawValue(),
      initialRooftop,
      settlementAccount: this.settlementForm.getRawValue(),
    };

    this.submitting.set(true);

    this.dealerService
      .onboard(payload)
      .pipe(
        concatMap((created: DealerDocument) => {
          if (extraRooftops.length === 0) {
            return of(created);
          }
          return from(extraRooftops).pipe(
            concatMap((rt) => this.dealerService.addRooftop(created.id, rt)),
            toArray(),
            map((docs) => docs[docs.length - 1] ?? created)
          );
        }),
        last()
      )
      .subscribe({
        next: (doc) => {
          this.submitting.set(false);
          this.resultModal.set({
            type: 'success',
            title: 'Dealer Onboarded!',
            message: `${doc.legalBusinessName} has been created with ${this.rooftopsList().length} rooftop(s).`,
            dealerId: doc.id,
          });
        },
        error: (err) => {
          this.submitting.set(false);
          this.resultModal.set({
            type: 'error',
            title: 'Onboarding Failed',
            message:
              err?.error?.message ||
              err?.error?.detail ||
              'Something went wrong while creating the dealer. Please verify the details and try again.',
          });
        },
      });
  }

  closeResultModal(): void {
    const modal = this.resultModal();
    this.resultModal.set(null);

    if (modal?.type === 'success') {
      const name = this.businessForm.controls.legalBusinessName.value;
      this.resetAll();
      this.showSnackbar(`Dealer "${name}" (${modal.dealerId}) has been created.`);
    }
  }

  resetAll(): void {
    this.businessForm.reset({ dealerTier: 'STANDARD' });
    this.rooftopForm.reset({ rooftopId: 'RT-01' });
    this.settlementForm.reset({ accountType: 'CURRENT_ACCOUNT' });
    this.rooftopsList.set([]);
    this.currentStep.set(1);
  }

  dismissSnackbar(): void {
    this.snackbarMessage.set(null);
    if (this.snackbarTimer) {
      clearTimeout(this.snackbarTimer);
      this.snackbarTimer = null;
    }
  }

  private showSnackbar(message: string): void {
    this.dismissSnackbar();
    this.snackbarMessage.set(message);
    this.snackbarTimer = setTimeout(() => {
      this.snackbarMessage.set(null);
    }, 4500);
  }
}
