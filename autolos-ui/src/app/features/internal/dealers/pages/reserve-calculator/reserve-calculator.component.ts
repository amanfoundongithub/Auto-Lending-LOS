import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { CurrencyPipe } from '@angular/common';
import { DealerService } from '../../dealer.service';
import {SectionCardComponent} from '../../../../../shared/ui/section-card/section-card.component';
import {StatusBadgeComponent} from '../../../../../shared/ui/status-badge/status-badge.component';
import {DealerReserveCalculationRequest, DealerReserveDetails} from '../../../../../shared/models/dealer.model';

@Component({
  selector: 'app-reserve-calculator',
  standalone: true,
  imports: [ReactiveFormsModule, CurrencyPipe, SectionCardComponent, StatusBadgeComponent],
  templateUrl: './reserve-calculator.component.html',
  styleUrl: './reserve-calculator.component.scss',
})
export class ReserveCalculatorComponent {
  private readonly fb = inject(FormBuilder);
  private readonly dealerService = inject(DealerService);

  readonly calculating = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly result = signal<DealerReserveDetails | null>(null);

  readonly form = this.fb.nonNullable.group({
    dealerId: ['', [Validators.required]],
    applicationId: ['APP-TEST-001', [Validators.required]],
    amountFinanced: [25000, [Validators.required, Validators.min(0.01)]],
    termMonths: [60, [Validators.required, Validators.min(12), Validators.max(84)]],
    baseTierBuyRate: [6.5, [Validators.required, Validators.min(0), Validators.max(35)]],
    requestedMarkupBps: [150, [Validators.required, Validators.min(0)]],
    discretionaryRateDiscountBps: [0, [Validators.required, Validators.min(0)]],
  });

  onCalculate(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const { dealerId, ...rest } = this.form.getRawValue();
    const payload: DealerReserveCalculationRequest = {
      ...rest,
      applicationId: rest.applicationId.trim(),
    };

    this.calculating.set(true);
    this.errorMessage.set(null);

    this.dealerService.calculateReserve(dealerId.trim(), payload).subscribe({
      next: (res) => {
        this.result.set(res);
        this.calculating.set(false);
      },
      error: (err) => {
        this.result.set(null);
        if (err?.status === 404) {
          this.errorMessage.set(`Dealer "${dealerId.trim()}" was not found.`);
        } else {
          this.errorMessage.set(
            err?.error?.message ||
            err?.error?.detail ||
            'Failed to calculate dealer reserve.'
          );
        }
        this.calculating.set(false);
      },
    });
  }
}
