import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AuthService } from '../../../../../core/auth/auth.service';
import { DEALER_ROLES } from '../../../../../shared/models/auth.model';
import { ApplicationResponse } from '../../../../../shared/models/application.model';
import { SectionCardComponent } from '../../../../../shared/ui/section-card/section-card.component';
import { StatusBadgeComponent } from '../../../../../shared/ui/status-badge/status-badge.component';
import { ApplicationService } from '../../application.service';

@Component({
  selector: 'app-application-detail',
  standalone: true,
  imports: [
    CurrencyPipe,
    DatePipe,
    RouterLink,
    SectionCardComponent,
    StatusBadgeComponent,
  ],
  templateUrl: './application-detail.component.html',
  styleUrl: './application-detail.component.scss',
})
export class ApplicationDetailComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly auth = inject(AuthService);
  private readonly applicationService = inject(ApplicationService);

  readonly applicationId = signal<string>('');
  readonly application = signal<ApplicationResponse | null>(null);
  readonly loading = signal(false);
  readonly submitting = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  readonly isDraft = computed(() => this.application()?.status === 'DRAFT');

  readonly canModifyDraft = computed(() => {
    this.auth.currentUser();
    return this.auth.hasAnyRole([DEALER_ROLES.DEALER_OPS, DEALER_ROLES.ADMIN]);
  });

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.applicationId.set(id);
      this.loadApplication(id);
    }
  }

  loadApplication(id: string): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    this.applicationService.getById(id).subscribe({
      next: (res) => {
        this.application.set(res);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(
          err?.error?.message ||
          err?.error?.detail ||
          'Failed to load loan application.'
        );
      },
    });
  }

  onSubmitDraft(): void {
    const app = this.application();
    if (!app || app.status !== 'DRAFT') return;

    this.submitting.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.applicationService.submit(app.applicationId).subscribe({
      next: (updated) => {
        this.submitting.set(false);
        this.application.set(updated);
        this.successMessage.set(
          `Application ${updated.applicationId} submitted. Current status: ${updated.status}.`
        );
      },
      error: (err) => {
        this.submitting.set(false);
        this.errorMessage.set(
          err?.error?.message ||
          err?.error?.detail ||
          'Failed to submit application draft.'
        );
      },
    });
  }

  statusVariant(status: string): 'success' | 'info' | 'warning' | 'danger' {
    switch ((status || '').toUpperCase()) {
      case 'DECIDED_APPROVED':
      case 'STIPULATIONS_CLEARED':
      case 'CONTRACT_SIGNED':
      case 'FUNDED':
        return 'success';
      case 'DECIDED_DECLINED':
      case 'CANCELLED':
      case 'EXPIRED':
      case 'RATE_EXPIRED':
      case 'UNDER_FRAUD_REVIEW':
        return 'danger';
      case 'DRAFT':
      case 'PENDING_MANUAL_REVIEW':
      case 'STIPULATIONS_PENDING':
      case 'DECIDED_COUNTER_OFFER':
      case 'DECIDED_CONDITIONALLY_APPROVED':
        return 'warning';
      default:
        return 'info';
    }
  }
}
