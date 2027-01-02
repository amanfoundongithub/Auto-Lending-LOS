import {Component, computed, inject, signal} from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { DealerService } from '../../dealer.service';
import {SectionCardComponent} from '../../../../../shared/ui/section-card/section-card.component';
import {StatusBadgeComponent} from '../../../../../shared/ui/status-badge/status-badge.component';
import {
  DealerOriginationProfileDto,
  DealerResponse,
  DealerStatus,
  DealerTier, UpdateGovernanceRequest
} from '../../../../../shared/models/dealer.model';
import {AuthService} from '../../../../../core/auth/auth.service';
import {DEALER_ROLES} from '../../../../../shared/models/auth.model';


@Component({
  selector: 'app-dealer-profile',
  standalone: true,
  imports: [ReactiveFormsModule, SectionCardComponent, StatusBadgeComponent],
  templateUrl: './dealer-profile.component.html',
  styleUrl: './dealer-profile.component.scss',
})
export class DealerProfileComponent {
  private readonly fb = inject(FormBuilder);
  private readonly dealerService = inject(DealerService);

  private readonly auth = inject(AuthService);

  readonly canManageGovernance = computed(() => {
    this.auth.currentUser();
    return this.auth.hasAnyRole([
      DEALER_ROLES.RISK_MANAGER,
      DEALER_ROLES.ADMIN,
    ]);
  });

  readonly statuses: DealerStatus[] = ['ACTIVE', 'PROBATION', 'SUSPENDED', 'TERMINATED'];
  readonly tiers: DealerTier[] = ['PLATINUM', 'GOLD', 'STANDARD', 'RESTRICTED'];

  readonly loadingProfile = signal(false);
  readonly updatingGovernance = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  readonly profile = signal<DealerOriginationProfileDto | null>(null);
  readonly governanceResult = signal<DealerResponse | null>(null);

  readonly lookupForm = this.fb.nonNullable.group({
    dealerId: ['', [Validators.required]],
    rooftopId: ['RT-01', [Validators.required]],
  });

  readonly governanceForm = this.fb.nonNullable.group({
    newStatus: ['' as DealerStatus | ''],
    newTier: ['' as DealerTier | ''],
    resetTermsToTierDefaults: [false],
    auditReason: [
      '',
      [Validators.required, Validators.minLength(10), Validators.maxLength(500)],
    ],
  });

  onLoadProfile(): void {
    if (this.lookupForm.invalid) {
      this.lookupForm.markAllAsTouched();
      return;
    }

    const { dealerId, rooftopId } = this.lookupForm.getRawValue();
    this.loadingProfile.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);
    this.governanceResult.set(null);

    this.dealerService.getOriginationProfile(dealerId.trim(), rooftopId.trim()).subscribe({
      next: (data) => {
        this.profile.set(data);
        this.loadingProfile.set(false);
      },
      error: (err) => {
        this.profile.set(null);
        this.errorMessage.set(
          err?.error?.message || err?.error?.detail || 'Failed to load dealer profile.'
        );
        this.loadingProfile.set(false);
      },
    });
  }

  onUpdateGovernance(): void {
    const current = this.profile();
    if (!current) return;

    if (this.governanceForm.invalid) {
      this.governanceForm.markAllAsTouched();
      return;
    }

    const raw = this.governanceForm.getRawValue();
    const payload: UpdateGovernanceRequest = {
      newStatus: raw.newStatus || null,
      newTier: raw.newTier || null,
      resetTermsToTierDefaults: raw.resetTermsToTierDefaults,
      auditReason: raw.auditReason.trim(),
    };

    this.updatingGovernance.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.dealerService.updateGovernance(current.dealerId, payload).subscribe({
      next: (res) => {
        this.governanceResult.set(res);
        this.successMessage.set(
          `Governance updated for ${res.legalBusinessName} (${res.status} · ${res.tier}).`
        );
        this.governanceForm.reset({
          newStatus: '',
          newTier: '',
          resetTermsToTierDefaults: false,
          auditReason: '',
        });
        this.updatingGovernance.set(false);
      },
      error: (err) => {
        this.errorMessage.set(
          err?.error?.message || err?.error?.detail || 'Failed to update governance.'
        );
        this.updatingGovernance.set(false);
      },
    });
  }

  statusVariant(status: DealerStatus): 'success' | 'warning' | 'danger' | 'neutral' {
    switch (status) {
      case 'ACTIVE':
        return 'success';
      case 'PROBATION':
        return 'warning';
      case 'SUSPENDED':
      case 'TERMINATED':
        return 'danger';
      default:
        return 'neutral';
    }
  }
}
