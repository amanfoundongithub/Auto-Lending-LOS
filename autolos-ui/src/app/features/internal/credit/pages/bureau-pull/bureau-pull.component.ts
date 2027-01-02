import { CurrencyPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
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
            pulledAt: new Date().toLocaleTimeString(),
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

  tierVariant(tier: string): 'success' | 'info' | 'warning' | 'danger' {
    const normalized = (tier || '').toUpperCase();
    if (normalized.includes('SUPER') || normalized.includes('PRIME')) {
      return 'success';
    }
    if (normalized.includes('NEAR')) {
      return 'info';
    }
    if (normalized.includes('SUB')) {
      return 'warning';
    }
    return 'danger';
  }
}
