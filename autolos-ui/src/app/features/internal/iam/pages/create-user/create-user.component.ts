import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { IamUserService } from '../../iam-user.service';
import { DEALER_ROLES, DealerRole } from '../../../../../shared/models/auth.model';
import {
  CreateUserRequest,
  IAM_USER_VALIDATION,
} from '../../../../../shared/models/iam-user.model';
import { SectionCardComponent } from '../../../../../shared/ui/section-card/section-card.component';

@Component({
  selector: 'app-create-user',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, SectionCardComponent],
  templateUrl: './create-user.component.html',
  styleUrl: './create-user.component.scss',
})
export class CreateUserComponent {
  private readonly fb = inject(FormBuilder);
  private readonly iamUserService = inject(IamUserService);
  private readonly router = inject(Router);

  readonly availableRoles: DealerRole[] = Object.values(DEALER_ROLES);
  readonly minPasswordLength = IAM_USER_VALIDATION.MIN_PASSWORD_LENGTH;

  readonly selectedRoles = signal<string[]>([DEALER_ROLES.DEALER_OPS]);
  readonly rolesTouched = signal(false);
  readonly submitting = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    fullName: ['', [Validators.required]],
    email: ['', [Validators.required, Validators.email]],
    temporaryPassword: [
      '',
      [Validators.required, Validators.minLength(this.minPasswordLength)],
    ],
    dealerId: [''],
    rooftopId: [''],
  });

  toggleRole(role: string): void {
    this.rolesTouched.set(true);
    this.selectedRoles.update((roles) =>
      roles.includes(role) ? roles.filter((r) => r !== role) : [...roles, role]
    );
  }

  hasRole(role: string): boolean {
    return this.selectedRoles().includes(role);
  }

  onSubmit(): void {
    this.rolesTouched.set(true);
    if (this.form.invalid || this.selectedRoles().length === 0) {
      this.form.markAllAsTouched();
      return;
    }

    const raw = this.form.getRawValue();
    const payload: CreateUserRequest = {
      fullName: raw.fullName.trim(),
      email: raw.email.trim(),
      temporaryPassword: raw.temporaryPassword,
      roles: this.selectedRoles(),
      dealerId: raw.dealerId.trim() || null,
      rooftopId: raw.rooftopId.trim().toUpperCase() || null,
    };

    this.submitting.set(true);
    this.errorMessage.set(null);

    this.iamUserService.createUser(payload).subscribe({
      next: () => {
        this.submitting.set(false);
        this.router.navigateByUrl('/internal/iam/users');
      },
      error: (err) => {
        this.submitting.set(false);
        this.errorMessage.set(
          err?.error?.message || err?.error?.detail || 'Failed to create user.'
        );
      },
    });
  }
}
