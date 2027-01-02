import { Component, OnInit, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { UserPrincipalSummary } from '../../../../../shared/models/auth.model';
import { SectionCardComponent } from '../../../../../shared/ui/section-card/section-card.component';
import { StatusBadgeComponent } from '../../../../../shared/ui/status-badge/status-badge.component';
import {IamUserService} from '../../iam-user.service';

@Component({
  selector: 'app-user-list',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, SectionCardComponent, StatusBadgeComponent],
  templateUrl: './user-list.component.html',
  styleUrl: './user-list.component.scss',
})
export class UserListComponent implements OnInit {
  private readonly iamUserService = inject(IamUserService);

  readonly dealerIdFilter = new FormControl('', { nonNullable: true });

  readonly users = signal<UserPrincipalSummary[]>([]);
  readonly loading = signal(false);
  readonly revokingUserId = signal<string | null>(null);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  ngOnInit(): void {
    this.loadUsers();
  }

  loadUsers(): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    const dealerId = this.dealerIdFilter.value.trim() || undefined;

    this.iamUserService.listUsers(dealerId).subscribe({
      next: (data) => {
        this.users.set(data);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(
          err?.error?.message || err?.error?.detail || 'Failed to load users.'
        );
      },
    });
  }

  clearFilter(): void {
    this.dealerIdFilter.setValue('');
    this.loadUsers();
  }

  revokeSessions(user: UserPrincipalSummary): void {
    this.revokingUserId.set(user.userId);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.iamUserService.revokeSessions(user.userId).subscribe({
      next: () => {
        this.revokingUserId.set(null);
        this.successMessage.set(`All active sessions revoked for ${user.email}.`);
      },
      error: (err) => {
        this.revokingUserId.set(null);
        this.errorMessage.set(
          err?.error?.message ||
          err?.error?.detail ||
          `Failed to revoke sessions for ${user.email}.`
        );
      },
    });
  }
}
