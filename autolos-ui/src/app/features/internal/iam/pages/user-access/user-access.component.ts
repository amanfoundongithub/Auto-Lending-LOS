import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { IamUserService } from '../../iam-user.service';
import {
  DEALER_ROLES,
  DealerRole,
  UserPrincipalSummary,
} from '../../../../../shared/models/auth.model';
import { UpdateUserAccessRequest } from '../../../../../shared/models/iam-user.model';
import { SectionCardComponent } from '../../../../../shared/ui/section-card/section-card.component';

@Component({
  selector: 'app-user-access',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, SectionCardComponent],
  templateUrl: './user-access.component.html',
  styleUrl: './user-access.component.scss',
})
export class UserAccessComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly iamUserService = inject(IamUserService);

  readonly availableRoles: DealerRole[] = Object.values(DEALER_ROLES);

  readonly user = signal<UserPrincipalSummary | null>(null);
  readonly selectedRoles = signal<string[]>([]);
  readonly rolesTouched = signal(false);

  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly revoking = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    dealerId: [''],
    rooftopId: [''],
    active: [true],
  });

  private userId = '';

  ngOnInit(): void {
    this.userId = this.route.snapshot.paramMap.get('userId') ?? '';
    if (!this.userId) {
      this.errorMessage.set('Missing user ID in route.');
      return;
    }
    this.loadUser();
  }

  loadUser(): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    this.iamUserService.getUser(this.userId).subscribe({
      next: (u) => {
        this.user.set(u);
        this.selectedRoles.set([...(u.roles ?? [])]);
        this.form.patchValue({
          dealerId: u.dealerId ?? '',
          rooftopId: u.rooftopId ?? '',
          active: true, // UserPrincipalSummary doesn't include active; adjust if you add it later
        });
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(
          err?.status === 404
            ? `User "${this.userId}" was not found.`
            : err?.error?.message || err?.error?.detail || 'Failed to load user.'
        );
      },
    });
  }

  toggleRole(role: string): void {
    this.rolesTouched.set(true);
    this.selectedRoles.update((roles) =>
      roles.includes(role) ? roles.filter((r) => r !== role) : [...roles, role]
    );
  }

  hasRole(role: string): boolean {
    return this.selectedRoles().includes(role);
  }

  onSave(): void {
    this.rolesTouched.set(true);
    if (this.selectedRoles().length === 0) {
      return;
    }

    const raw = this.form.getRawValue();
    const payload: UpdateUserAccessRequest = {
      roles: this.selectedRoles(),
      dealerId: raw.dealerId.trim() || null,
      rooftopId: raw.rooftopId.trim().toUpperCase() || null,
      active: raw.active,
    };

    this.saving.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.iamUserService.updateUserAccess(this.userId, payload).subscribe({
      next: (updated) => {
        this.user.set(updated);
        this.selectedRoles.set([...(updated.roles ?? [])]);
        this.saving.set(false);
        this.successMessage.set('User access updated successfully.');
      },
      error: (err) => {
        this.saving.set(false);
        this.errorMessage.set(
          err?.error?.message ||
          err?.error?.detail ||
          'Failed to update user access.'
        );
      },
    });
  }

  onRevokeSessions(): void {
    this.revoking.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.iamUserService.revokeSessions(this.userId).subscribe({
      next: () => {
        this.revoking.set(false);
        this.successMessage.set('All active sessions revoked for this user.');
      },
      error: (err) => {
        this.revoking.set(false);
        this.errorMessage.set(
          err?.error?.message ||
          err?.error?.detail ||
          'Failed to revoke sessions.'
        );
      },
    });
  }
}
