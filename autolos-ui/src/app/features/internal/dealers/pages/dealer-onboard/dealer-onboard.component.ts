import {Component, inject, signal} from '@angular/core';
import {FormBuilder, ReactiveFormsModule, Validators} from '@angular/forms';
import {SectionCardComponent} from '../../../../../shared/ui/section-card/section-card.component';
import {DealerService} from '../../dealer.service';
import {
  DEALER_VALIDATION,
  DealerDocument,
  DealerTier, OnboardDealerRequest,
  SettlementAccountType
} from '../../../../../shared/models/dealer.model';

@Component({
  selector: 'app-dealer-onboard',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    SectionCardComponent
  ],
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

  readonly submitting = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly createdDealer = signal<DealerDocument | null>(null);

  readonly form = this.fb.nonNullable.group({
    legalBusinessName: ['', [Validators.required, Validators.maxLength(150)]],
    dbaName: ['', [Validators.required, Validators.maxLength(150)]],
    taxId: ['', [Validators.required, Validators.pattern(DEALER_VALIDATION.TAX_ID)]],
    dealerLicenseNumber: ['', [Validators.required, Validators.maxLength(40)]],
    licenseExpiryDate: ['', [Validators.required]],
    stateCode: ['', [Validators.required, Validators.pattern(DEALER_VALIDATION.STATE_CODE)]],
    dealerTier: ['STANDARD' as DealerTier],

    initialRooftop: this.fb.nonNullable.group({
      rooftopId: ['RT-01', [Validators.required, Validators.pattern(DEALER_VALIDATION.ROOFTOP_ID)]],
      name: ['', [Validators.required, Validators.maxLength(120)]],
      streetAddress: ['', [Validators.required, Validators.maxLength(200)]],
      city: ['', [Validators.required, Validators.maxLength(80)]],
      state: ['', [Validators.required, Validators.pattern(DEALER_VALIDATION.STATE_CODE)]],
      postalCode: ['', [Validators.required, Validators.pattern(DEALER_VALIDATION.POSTAL_CODE)]],
      phone: ['', [Validators.required, Validators.pattern(DEALER_VALIDATION.PHONE)]],
      generalManagerName: ['', [Validators.required, Validators.maxLength(100)]],
    }),

    settlementAccount: this.fb.nonNullable.group({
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
    }),
  });

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.submitting.set(true);
    this.errorMessage.set(null);
    this.createdDealer.set(null);

    const payload: OnboardDealerRequest = this.form.getRawValue();

    this.dealerService.onboard(payload).subscribe({
      next: (doc) => {
        this.createdDealer.set(doc);
        this.submitting.set(false);
      },
      error: (err) => {
        this.errorMessage.set(
          err?.error?.message || err?.error?.detail || 'Failed to onboard dealer.'
        );
        this.submitting.set(false);
      },
    });
  }

  onReset(): void {
    this.form.reset({
      dealerTier: 'STANDARD',
      initialRooftop: { rooftopId: 'RT-01' },
      settlementAccount: { accountType: 'CURRENT_ACCOUNT' },
    });
    this.errorMessage.set(null);
    this.createdDealer.set(null);
  }

}
