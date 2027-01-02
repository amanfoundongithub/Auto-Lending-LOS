import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../../../../core/auth/auth.service';
import { DEALER_ROLES } from '../../../../../shared/models/auth.model';
import {
  ApplicantDto,
  Customer,
  MergeCustomersRequest,
} from '../../../../../shared/models/customer.model';
import { SectionCardComponent } from '../../../../../shared/ui/section-card/section-card.component';
import { StatusBadgeComponent } from '../../../../../shared/ui/status-badge/status-badge.component';
import { CustomerService } from '../../customer.service';

@Component({
  selector: 'app-customer-list',
  standalone: true,
  imports: [
    CurrencyPipe,
    ReactiveFormsModule,
    RouterLink,
    SectionCardComponent,
    StatusBadgeComponent,
  ],
  templateUrl: './customer-list.component.html',
  styleUrl: './customer-list.component.scss',
})
export class CustomerListComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);
  private readonly auth = inject(AuthService);
  private readonly customerService = inject(CustomerService);

  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);
  readonly customers = signal<Customer[]>([]);

  // Modal state
  readonly showResolveModal = signal(false);
  readonly showMergeModal = signal(false);
  readonly modalSubmitting = signal(false);
  readonly modalError = signal<string | null>(null);

  // RBAC flags
  readonly canCreateOrResolve = computed(() => {
    this.auth.currentUser();
    return this.auth.hasAnyRole([
      DEALER_ROLES.DEALER_OPS,
      DEALER_ROLES.CREDIT_UNDERWRITER,
      DEALER_ROLES.ADMIN,
    ]);
  });

  readonly canMerge = computed(() => {
    this.auth.currentUser();
    return this.auth.hasAnyRole([DEALER_ROLES.RISK_MANAGER, DEALER_ROLES.ADMIN]);
  });

  readonly searchControl = this.fb.nonNullable.control('');

  readonly resolveForm = this.fb.nonNullable.group({
    firstName: ['', [Validators.required]],
    lastName: ['', [Validators.required]],
    dateOfBirth: ['', [Validators.required]],
    taxId: ['', [Validators.required]],
    email: ['', [Validators.required, Validators.email]],
    phoneNumber: ['', [Validators.required]],
    monthlyGrossIncome: [5000, [Validators.required, Validators.min(0)]],
    monthlyHousingExpense: [1500, [Validators.required, Validators.min(0)]],
    employerName: [''],
    employmentDurationMonths: [24],
    applicationId: [''],
  });

  readonly mergeForm = this.fb.nonNullable.group({
    survivingCustomerId: ['', [Validators.required]],
    duplicateCustomerId: ['', [Validators.required]],
    auditReason: ['', [Validators.required]],
  });

  ngOnInit(): void {
    this.loadCustomers();
  }

  loadCustomers(): void {
    const query = this.searchControl.getRawValue().trim();
    this.loading.set(true);
    this.errorMessage.set(null);

    this.customerService.search(query || undefined).subscribe({
      next: (res) => {
        this.customers.set(res ?? []);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(
          err?.error?.message || err?.error?.detail || 'Failed to load customers.'
        );
      },
    });
  }

  clearSearch(): void {
    this.searchControl.setValue('');
    this.loadCustomers();
  }

  openResolveModal(): void {
    this.modalError.set(null);
    this.resolveForm.reset({
      firstName: '',
      lastName: '',
      dateOfBirth: '',
      taxId: '',
      email: '',
      phoneNumber: '',
      monthlyGrossIncome: 5000,
      monthlyHousingExpense: 1500,
      employerName: '',
      employmentDurationMonths: 24,
      applicationId: '',
    });
    this.showResolveModal.set(true);
  }

  submitResolve(): void {
    if (this.resolveForm.invalid) {
      this.resolveForm.markAllAsTouched();
      return;
    }

    const raw = this.resolveForm.getRawValue();
    const payload: ApplicantDto = {
      firstName: raw.firstName.trim(),
      lastName: raw.lastName.trim(),
      dateOfBirth: raw.dateOfBirth,
      taxId: raw.taxId.trim(),
      email: raw.email.trim(),
      phoneNumber: raw.phoneNumber.trim(),
      monthlyGrossIncome: Number(raw.monthlyGrossIncome),
      monthlyHousingExpense: Number(raw.monthlyHousingExpense),
      employerName: raw.employerName.trim() || undefined,
      employmentDurationMonths: raw.employmentDurationMonths
        ? Number(raw.employmentDurationMonths)
        : undefined,
      applicationId: raw.applicationId.trim() || null,
    };

    this.modalSubmitting.set(true);
    this.modalError.set(null);

    this.customerService.resolve(payload).subscribe({
      next: (customer) => {
        this.modalSubmitting.set(false);
        this.showResolveModal.set(false);
        this.successMessage.set(
          `Resolved customer ${customer.firstName} ${customer.lastName} (${customer.id}).`
        );
        this.router.navigate(['/internal/customers', customer.id]);
      },
      error: (err) => {
        this.modalSubmitting.set(false);
        this.modalError.set(
          err?.error?.message ||
          err?.error?.detail ||
          'Failed to resolve applicant.'
        );
      },
    });
  }

  openMergeModal(): void {
    this.modalError.set(null);
    this.mergeForm.reset();
    this.showMergeModal.set(true);
  }

  submitMerge(): void {
    if (this.mergeForm.invalid) {
      this.mergeForm.markAllAsTouched();
      return;
    }

    const raw = this.mergeForm.getRawValue();
    if (raw.survivingCustomerId.trim() === raw.duplicateCustomerId.trim()) {
      this.modalError.set('Surviving and duplicate customer IDs must be different.');
      return;
    }

    const payload: MergeCustomersRequest = {
      survivingCustomerId: raw.survivingCustomerId.trim(),
      duplicateCustomerId: raw.duplicateCustomerId.trim(),
      auditReason: raw.auditReason.trim(),
    };

    this.modalSubmitting.set(true);
    this.modalError.set(null);

    this.customerService.merge(payload).subscribe({
      next: (merged) => {
        this.modalSubmitting.set(false);
        this.showMergeModal.set(false);
        this.successMessage.set(
          `Merged duplicate ${payload.duplicateCustomerId} into ${merged.id}.`
        );
        this.loadCustomers();
      },
      error: (err) => {
        this.modalSubmitting.set(false);
        this.modalError.set(
          err?.error?.message || err?.error?.detail || 'Failed to merge customers.'
        );
      },
    });
  }

  statusVariant(status: string): 'success' | 'info' | 'warning' | 'danger' {
    switch ((status || '').toUpperCase()) {
      case 'ACTIVE':
        return 'success';
      case 'MERGED':
        return 'info';
      case 'INACTIVE':
        return 'warning';
      case 'FLAGGED_SANCTIONS':
        return 'danger';
      default:
        return 'info';
    }
  }

  verificationVariant(status: string): 'success' | 'info' | 'warning' | 'danger' {
    const s = (status || '').toUpperCase();
    if (s === 'VERIFIED' || s === 'CLEAR' || s === 'PASSED') return 'success';
    if (s === 'PENDING') return 'warning';
    if (s === 'FAILED' || s === 'FLAGGED' || s === 'SANCTIONED' || s === 'HIT') {
      return 'danger';
    }
    return 'info';
  }
}
