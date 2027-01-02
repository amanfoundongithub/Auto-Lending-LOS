import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AuthService } from '../../../../../core/auth/auth.service';
import { DEALER_ROLES } from '../../../../../shared/models/auth.model';
import {
  Customer,
  CustomerExposureResponse,
  CustomerRelationshipType,
  LinkRelationshipsRequest,
  VerificationRequest,
} from '../../../../../shared/models/customer.model';
import { SectionCardComponent } from '../../../../../shared/ui/section-card/section-card.component';
import { StatusBadgeComponent } from '../../../../../shared/ui/status-badge/status-badge.component';
import { CustomerService } from '../../customer.service';

@Component({
  selector: 'app-customer-detail',
  standalone: true,
  imports: [
    CurrencyPipe,
    DatePipe,
    ReactiveFormsModule,
    RouterLink,
    SectionCardComponent,
    StatusBadgeComponent,
  ],
  templateUrl: './customer-detail.component.html',
  styleUrl: './customer-detail.component.scss',
})
export class CustomerDetailComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly auth = inject(AuthService);
  private readonly customerService = inject(CustomerService);

  readonly relationshipTypes: CustomerRelationshipType[] = [
    'SPOUSE',
    'PARENT',
    'CHILD',
    'CO_APPLICANT',
    'CO_SIGNER',
    'HOUSEHOLD_MEMBER',
    'GUARANTOR',
    'OTHER',
  ];

  readonly customerId = signal<string>('');
  readonly customer = signal<Customer | null>(null);
  readonly exposure = signal<CustomerExposureResponse | null>(null);

  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  // Action states
  readonly deactivating = signal(false);
  readonly linking = signal(false);
  readonly verifying = signal(false);
  readonly selectedFile = signal<File | null>(null);

  // RBAC flags
  readonly canEditOrVerify = computed(() => {
    this.auth.currentUser();
    return this.auth.hasAnyRole([
      DEALER_ROLES.DEALER_OPS,
      DEALER_ROLES.CREDIT_UNDERWRITER,
      DEALER_ROLES.ADMIN,
    ]);
  });

  readonly canLinkRelationships = computed(() => {
    this.auth.currentUser();
    return this.auth.hasAnyRole([
      DEALER_ROLES.DEALER_OPS,
      DEALER_ROLES.CREDIT_UNDERWRITER,
      DEALER_ROLES.RISK_MANAGER,
      DEALER_ROLES.ADMIN,
    ]);
  });

  readonly canDeactivate = computed(() => {
    this.auth.currentUser();
    return this.auth.hasAnyRole([DEALER_ROLES.RISK_MANAGER, DEALER_ROLES.ADMIN]);
  });

  readonly linkForm = this.fb.nonNullable.group({
    applicationId: ['', [Validators.required]],
    coCustomerId: ['', [Validators.required]],
    relationshipType: ['CO_APPLICANT' as CustomerRelationshipType, [Validators.required]],
  });

  readonly verifyForm = this.fb.nonNullable.group({
    verificationType: ['GOVERNMENT_ID', [Validators.required]],
  });

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.customerId.set(id);
      this.loadAll(id);
    }
  }

  loadAll(id: string): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    this.customerService.getById(id).subscribe({
      next: (customer) => {
        this.customer.set(customer);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(
          err?.error?.message ||
          err?.error?.detail ||
          'Failed to load customer details.'
        );
      },
    });

    this.customerService.getExposure(id).subscribe({
      next: (exp) => this.exposure.set(exp),
      error: () => {
        // Non-fatal: keep profile visible even if exposure call fails
      },
    });
  }

  onDeactivate(): void {
    const c = this.customer();
    if (!c || c.status === 'INACTIVE') return;

    this.deactivating.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.customerService.deactivate(c.id).subscribe({
      next: () => {
        this.deactivating.set(false);
        this.successMessage.set(`Customer ${c.id} has been deactivated.`);
        this.loadAll(c.id);
      },
      error: (err) => {
        this.deactivating.set(false);
        this.errorMessage.set(
          err?.error?.message ||
          err?.error?.detail ||
          'Failed to deactivate customer.'
        );
      },
    });
  }

  onLinkRelationship(): void {
    if (this.linkForm.invalid) {
      this.linkForm.markAllAsTouched();
      return;
    }

    const raw = this.linkForm.getRawValue();
    const payload: LinkRelationshipsRequest = {
      primaryCustomerId: this.customerId(),
      applicationId: raw.applicationId.trim(),
      coApplicants: [
        {
          coCustomerId: raw.coCustomerId.trim(),
          relationshipType: raw.relationshipType,
        },
      ],
    };

    this.linking.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.customerService.linkRelationships(payload).subscribe({
      next: () => {
        this.linking.set(false);
        this.linkForm.reset({
          applicationId: '',
          coCustomerId: '',
          relationshipType: 'CO_APPLICANT',
        });
        this.successMessage.set('Household relationship linked successfully.');
        this.loadAll(this.customerId());
      },
      error: (err) => {
        this.linking.set(false);
        this.errorMessage.set(
          err?.error?.message ||
          err?.error?.detail ||
          'Failed to link relationship.'
        );
      },
    });
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] ?? null;
    this.selectedFile.set(file);
  }

  onVerifySubmit(): void {
    const file = this.selectedFile();
    if (!file) {
      this.errorMessage.set('Please select a document file to upload for verification.');
      return;
    }

    const user = this.auth.currentUser();
    const verifiedBy = user?.email || user?.userId || 'internal-user';

    const request: VerificationRequest = {
      verifiedBy,
      verifyCustomerId: this.customerId(),
      verificationType: this.verifyForm.getRawValue().verificationType.trim(),
    };

    this.verifying.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.customerService.verify(file, request).subscribe({
      next: (msg) => {
        this.verifying.set(false);
        this.selectedFile.set(null);
        this.successMessage.set(msg || 'Successfully sent for verification.');
        this.loadAll(this.customerId());
      },
      error: (err) => {
        this.verifying.set(false);
        this.errorMessage.set(
          err?.error?.message ||
          err?.error?.detail ||
          'Failed to submit verification document.'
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
