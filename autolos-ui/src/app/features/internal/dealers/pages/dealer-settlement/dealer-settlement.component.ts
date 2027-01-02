import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { CurrencyPipe } from '@angular/common';
import { DealerService } from '../../dealer.service';
import {SectionCardComponent} from '../../../../../shared/ui/section-card/section-card.component';
import {StatusBadgeComponent} from '../../../../../shared/ui/status-badge/status-badge.component';
import {DealerSettlementInstructionsDto} from '../../../../../shared/models/dealer.model';

@Component({
  selector: 'app-dealer-settlement',
  standalone: true,
  imports: [ReactiveFormsModule, CurrencyPipe, SectionCardComponent, StatusBadgeComponent],
  templateUrl: './dealer-settlement.component.html',
  styleUrl: './dealer-settlement.component.scss',
})
export class DealerSettlementComponent {
  private readonly fb = inject(FormBuilder);
  private readonly dealerService = inject(DealerService);

  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly instructions = signal<DealerSettlementInstructionsDto | null>(null);

  readonly lookupForm = this.fb.nonNullable.group({
    dealerId: ['', [Validators.required]],
  });

  onLoadInstructions(): void {
    if (this.lookupForm.invalid) {
      this.lookupForm.markAllAsTouched();
      return;
    }

    const { dealerId } = this.lookupForm.getRawValue();
    this.loading.set(true);
    this.errorMessage.set(null);

    this.dealerService.getSettlementInstructions(dealerId.trim()).subscribe({
      next: (data) => {
        this.instructions.set(data);
        this.loading.set(false);
      },
      error: (err) => {
        this.instructions.set(null);
        this.errorMessage.set(
          err?.error?.message || err?.error?.detail || 'Failed to load settlement instructions.'
        );
        this.loading.set(false);
      },
    });
  }
}
