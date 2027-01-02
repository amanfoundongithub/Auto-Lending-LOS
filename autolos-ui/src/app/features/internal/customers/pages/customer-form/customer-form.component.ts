import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import {
  Address,
  CustomerRequest,
} from '../../../../../shared/models/customer.model';
import { SectionCardComponent } from '../../../../../shared/ui/section-card/section-card.component';
import { CustomerService } from '../../customer.service';

@Component({
  selector: 'app-customer-form',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, SectionCardComponent],
  templateUrl: './customer-form.component.html',
  styleUrl: './customer-form.component.scss',
})
export class CustomerFormComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly customerService = inject(CustomerService);

  readonly customerId = signal<string | null>(null);
  readonly isEditMode = signal(false);
  readonly loading = signal(false);
  readonly submitting = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    firstName: ['', [Validators.required]],
    lastName: ['', [Validators.required]],
    email: ['', [Validators.required, Validators.email]],
    phoneNumber: ['', [Validators.required]],
    dateOfBirth: [''],
    taxIdentifier: [''],
    address: this.fb.nonNullable.group({
      addressLine1: [''],
      addressLine2: [''],
      city: [''],
      state: [''],
      country: [''],
      postalCode: [''],
    }),
  });

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.customerId.set(id);
      this.isEditMode.set(true);
      this.loadCustomer(id);
    }
  }

  private loadCustomer(id: string): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    this.customerService.getById(id).subscribe({
      next: (customer) => {
        const latestAddress = customer.address?.[customer.address.length - 1];
        this.form.patchValue({
          firstName: customer.firstName ?? '',
          lastName: customer.lastName ?? '',
          email: customer.email?.[customer.email.length - 1] ?? '',
          phoneNumber:
            customer.phoneNumber?.[customer.phoneNumber.length - 1] ?? '',
          dateOfBirth: customer.dateOfBirth ?? '',
          taxIdentifier: customer.taxIdentifier ?? '',
          address: {
            addressLine1: latestAddress?.addressLine1 ?? '',
            addressLine2: latestAddress?.addressLine2 ?? '',
            city: latestAddress?.city ?? '',
            state: latestAddress?.state ?? '',
            country: latestAddress?.country ?? '',
            postalCode: latestAddress?.postalCode ?? '',
          },
        });
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(
          err?.error?.message ||
          err?.error?.detail ||
          'Failed to load customer for editing.'
        );
      },
    });
  }

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const raw = this.form.getRawValue();
    const hasAddressInput = Boolean(
      raw.address.addressLine1.trim() ||
      raw.address.city.trim() ||
      raw.address.state.trim() ||
      raw.address.postalCode.trim()
    );

    const address: Address | null = hasAddressInput
      ? {
        addressLine1: raw.address.addressLine1.trim(),
        addressLine2: raw.address.addressLine2.trim() || undefined,
        city: raw.address.city.trim(),
        state: raw.address.state.trim(),
        country: raw.address.country.trim(),
        postalCode: raw.address.postalCode.trim(),
      }
      : null;

    const payload: CustomerRequest = {
      firstName: raw.firstName.trim(),
      lastName: raw.lastName.trim(),
      email: raw.email.trim(),
      phoneNumber: raw.phoneNumber.trim(),
      dateOfBirth: raw.dateOfBirth || undefined,
      taxIdentifier: raw.taxIdentifier.trim() || undefined,
      address,
    };

    this.submitting.set(true);
    this.errorMessage.set(null);

    const id = this.customerId();
    const request$ = id
      ? this.customerService.update(id, payload)
      : this.customerService.create(payload);

    request$.subscribe({
      next: (saved) => {
        this.submitting.set(false);
        this.router.navigate(['/internal/customers', saved.id]);
      },
      error: (err) => {
        this.submitting.set(false);
        this.errorMessage.set(
          err?.error?.message ||
          err?.error?.detail ||
          `Failed to ${this.isEditMode() ? 'update' : 'create'} customer.`
        );
      },
    });
  }
}
