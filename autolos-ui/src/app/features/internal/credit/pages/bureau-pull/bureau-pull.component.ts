import { CurrencyPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { CreditService } from '../../credit.service';
import {
  CreditBureauPullRequest,
  CreditBureauReportResponse,
} from '../../../../../shared/models/credit.model';
import { SectionCardComponent } from '../../../../../shared/ui/section-card/section-card.component';
import { StatusBadgeComponent } from '../../../../../shared/ui/status-badge/status-badge.component';

interface SessionPullEntry {
  pulledAt: string;
  applicantName: string;
  report: CreditBureauReportResponse;
}

@Component({
  selector: 'app-bureau-pull',
  standalone: true,
  imports: [
    CurrencyPipe,
    ReactiveFormsModule,
    SectionCardComponent,
    StatusBadgeComponent,
  ],
  templateUrl: './bureau-pull.component.html',
  styleUrl: './bureau-pull.component.scss',
})
export class BureauPullComponent {
  private readonly fb = inject(FormBuilder);
  private readonly creditService = inject(CreditService);

  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly report = signal<CreditBureauReportResponse | null>(null);
  readonly sessionHistory = signal<SessionPullEntry[]>([]);

  readonly form = this.fb.nonNullable.group({
    applicantTaxId: ['', [Validators.required]],
    firstName: ['', [Validators.required]],
    lastName: ['', [Validators.required]],
    dateOfBirth: ['', [Validators.required]],
  });

  /** Total balance across all returned tradelines */
  readonly totalTradelineBalance = computed(() => {
    const r = this.report();
    if (!r) return 0;
    return r.tradelines.reduce((sum, t) => sum + (Number(t.balance) || 0), 0);
  });

  /** Total monthly payment across all returned tradelines */
  readonly totalTradelinePayment = computed(() => {
    const r = this.report();
    if (!r) return 0;
    return r.tradelines.reduce((sum, t) => sum + (Number(t.monthlyPayment) || 0), 0);
  });

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const raw = this.form.getRawValue();
    const payload: CreditBureauPullRequest = {
      applicantTaxId: raw.applicantTaxId.trim(),
      firstName: raw.firstName.trim(),
      lastName: raw.lastName.trim(),
      dateOfBirth: raw.dateOfBirth.trim(),
    };

    this.loading.set(true);
    this.errorMessage.set(null);

    this.creditService.pullReport(payload).subscribe({
      next: (res) => {
        this.report.set(res);
        this.sessionHistory.update((history) => [
          {
            pulledAt: new Date().toLocaleTimeString([], {
              hour: '2-digit',
              minute: '2-digit',
              second: '2-digit',
            }),
            applicantName: `${payload.firstName} ${payload.lastName}`,
            report: res,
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
          'Failed to pull credit bureau report.'
        );
      },
    });
  }

  selectFromHistory(entry: SessionPullEntry): void {
    this.report.set(entry.report);
    this.errorMessage.set(null);
  }

  /** Normalized position (0–100%) on a 300–850 credit score scale */
  scorePercent(score: number): number {
    const clamped = Math.min(850, Math.max(300, score));
    return ((clamped - 300) / 550) * 100;
  }

  scoreBarColor(tier: string): string {
    const variant = this.tierVariant(tier);
    if (variant === 'success') return 'bg-emerald-500';
    if (variant === 'info') return 'bg-brand-indigo';
    if (variant === 'warning') return 'bg-amber-500';
    return 'bg-rose-500';
  }

  /** Fixed ordering: check NEAR before PRIME so NEAR_PRIME isn't green */
  tierVariant(tier: string): 'success' | 'info' | 'warning' | 'danger' {
    const normalized = (tier || '').toUpperCase();
    if (normalized.includes('NEAR')) {
      return 'info';
    }
    if (normalized.includes('SUB')) {
      return 'warning';
    }
    if (normalized.includes('SUPER') || normalized.includes('PRIME')) {
      return 'success';
    }
    return 'danger';
  }

  /** Splits "LATE_PAYMENT_30_DAYS: Reported within last 12 months" cleanly */
  splitRemark(remark: string): { code: string | null; text: string } {
    const idx = remark.indexOf(':');
    if (idx === -1) return { code: null, text: remark };
    return {
      code: remark.slice(0, idx).trim(),
      text: remark.slice(idx + 1).trim(),
    };
  }
}
