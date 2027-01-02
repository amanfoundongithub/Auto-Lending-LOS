import { Component, inject, signal } from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { AuthService } from '../../../../../core/auth/auth.service';
import { IamUserService } from '../../iam-user.service';
import {
  ChangePasswordRequest,
  IAM_USER_VALIDATION,
} from '../../../../../shared/models/iam-user.model';
import { SectionCardComponent } from '../../../../../shared/ui/section-card/section-card.component';

function passwordsMatchValidator(control: AbstractControl): ValidationErrors | null {
  const newPassword = control.get('newPassword')?.value;
  const confirmPassword = control.get('confirmPassword')?.value;
  if (!newPassword || !confirmPassword) return null;
  return newPassword === confirmPassword ? null : { mismatch: true };
}

@Component({
  selector: 'app-change-password',
  standalone: true,
  imports: [ReactiveFormsModule, SectionCardComponent],
  templateUrl: './change-password.component.html',
  styleUrl: './change-password.component.scss',
})
export class ChangePasswordComponent {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly iamUserService = inject(IamUserService);

  readonly minPasswordLength = IAM_USER_VALIDATION.MIN_PASSWORD_LENGTH;

  readonly submitting = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group(
    {
      currentPassword: ['', [Validators.required]],
      newPassword: [
        '',
        [Validators.required, Validators.minLength(this.minPasswordLength)],
      ],
      confirmPassword: ['', [Validators.required]],
    },
    { validators: passwordsMatchValidator }
  );

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const user = this.auth.currentUser();
    if (!user?.userId) {
      this.errorMessage.set('Unable to identify the current user. Please sign in again.');
      return;
    }

    const { currentPassword, newPassword } = this.form.getRawValue();
    const payload: ChangePasswordRequest = { currentPassword, newPassword };

    this.submitting.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.iamUserService.changePassword(user.userId, payload).subscribe({
      next: () => {
        this.submitting.set(false);
        this.form.reset();
        this.successMessage.set('Password updated successfully.');
      },
      error: (err) => {
        this.submitting.set(false);
        if (err?.status === 400 || err?.status === 401) {
          this.errorMessage.set(
            err?.error?.message ||
            err?.error?.detail ||
            'Current password is incorrect or new password does not meet policy requirements.'
          );
        } else {
          this.errorMessage.set(
            err?.error?.message || err?.error?.detail || 'Failed to change password.'
          );
        }
      },
    });
  }
}
