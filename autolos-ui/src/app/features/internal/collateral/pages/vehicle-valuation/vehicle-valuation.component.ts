import { CurrencyPipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { CollateralService } from '../../collateral.service';
import {
  COLLATERAL_VALIDATION,
  VEHICLE_CONDITIONS,
  VehicleValuationRequest,
  VehicleValuationResponse,
} from '../../../../../shared/models/collateral.model';
import { SectionCardComponent } from '../../../../../shared/ui/section-card/section-card.component';
import { StatusBadgeComponent } from '../../../../../shared/ui/status-badge/status-badge.component';

interface SessionValuationEntry {
  evaluatedAt: string;
  label: string;
  purchasePrice: number;
  response: VehicleValuationResponse;
}

@Component({
  selector: 'app-vehicle-valuation',
  standalone: true,
  imports: [
    CurrencyPipe,
    DecimalPipe,
    ReactiveFormsModule,
    SectionCardComponent,
    StatusBadgeComponent,
  ],
  templateUrl: './vehicle-valuation.component.html',
  styleUrl: './vehicle-valuation.component.scss',
})
export class VehicleValuationComponent {
  private readonly fb = inject(FormBuilder);
  private readonly collateralService = inject(CollateralService);

  readonly validation = COLLATERAL_VALIDATION;
  readonly conditions = VEHICLE_CONDITIONS;

  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly result = signal<VehicleValuationResponse | null>(null);
  readonly lastPurchasePrice = signal<number | null>(null);
  readonly sessionHistory = signal<SessionValuationEntry[]>([]);

  readonly form = this.fb.nonNullable.group({
    vin: [
      '',
      [
        Validators.required,
        Validators.minLength(this.validation.VIN_MIN_LENGTH),
        Validators.maxLength(this.validation.VIN_MAX_LENGTH),
      ],
    ],
    make: ['', [Validators.required]],
    model: ['', [Validators.required]],
    year: [
      new Date().getFullYear() - 2,
      [Validators.required, Validators.min(this.validation.MIN_YEAR)],
    ],
    mileage: [25000, [Validators.required, Validators.min(0)]],
    condition: ['GOOD', [Validators.required]],
    purchasePrice: [
      24500,
      [Validators.required, Validators.min(this.validation.MIN_PURCHASE_PRICE)],
    ],
    loanTermMonths: [
      60,
      [
        Validators.required,
        Validators.min(this.validation.MIN_TERM_MONTHS),
        Validators.max(this.validation.MAX_TERM_MONTHS),
      ],
    ],
  });

  /** Calculated LTV = purchasePrice / retailValue * 100 */
  readonly calculatedLtv = computed(() => {
    const res = this.result();
    const price = this.lastPurchasePrice();
    if (!res || !price || !res.retailValue || res.retailValue <= 0) return null;
    return (price / res.retailValue) * 100;
  });

  /** Retail - Wholesale spread */
  readonly valueSpread = computed(() => {
    const res = this.result();
    if (!res) return 0;
    return res.retailValue - res.wholesaleValue;
  });

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const raw = this.form.getRawValue();
    const payload: VehicleValuationRequest = {
      vin: raw.vin.trim().toUpperCase(),
      make: raw.make.trim(),
      model: raw.model.trim(),
      year: Number(raw.year),
      mileage: Number(raw.mileage),
      condition: raw.condition,
      purchasePrice: Number(raw.purchasePrice),
      loanTermMonths: Number(raw.loanTermMonths),
    };

    this.loading.set(true);
    this.errorMessage.set(null);

    this.collateralService.valuate(payload).subscribe({
      next: (res) => {
        this.result.set(res);
        this.lastPurchasePrice.set(payload.purchasePrice);
        this.sessionHistory.update((history) => [
          {
            evaluatedAt: new Date().toLocaleTimeString([], {
              hour: '2-digit',
              minute: '2-digit',
              second: '2-digit',
            }),
            label: `${payload.year} ${payload.make} ${payload.model}`,
            purchasePrice: payload.purchasePrice,
            response: res,
          },
          ...history,
        ]);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(
          err?.error?.message ||
          err?.error?.detail ||
          'Failed to evaluate vehicle collateral.'
        );
      },
    });
  }

  selectFromHistory(entry: SessionValuationEntry): void {
    this.result.set(entry.response);
    this.lastPurchasePrice.set(entry.purchasePrice);
    this.errorMessage.set(null);
  }
}
