import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { DealerService } from '../../dealer.service';
import {SectionCardComponent} from '../../../../../shared/ui/section-card/section-card.component';
import {StatusBadgeComponent} from '../../../../../shared/ui/status-badge/status-badge.component';
import {
  AddRooftopRequest,
  DEALER_VALIDATION,
  DealerDocument,
  RooftopBranch
} from '../../../../../shared/models/dealer.model';

@Component({
  selector: 'app-dealer-rooftops',
  standalone: true,
  imports: [ReactiveFormsModule, SectionCardComponent, StatusBadgeComponent],
  templateUrl: './dealer-rooftops.component.html',
  styleUrl: './dealer-rooftops.component.scss',
})
export class DealerRooftopsComponent {
  private readonly fb = inject(FormBuilder);
  private readonly dealerService = inject(DealerService);

  readonly submitting = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);
  readonly rooftops = signal<RooftopBranch[]>([]);

  readonly form = this.fb.nonNullable.group({
    dealerId: ['', [Validators.required]],
    rooftopId: ['', [Validators.required, Validators.pattern(DEALER_VALIDATION.ROOFTOP_ID)]],
    name: ['', [Validators.required, Validators.maxLength(120)]],
    streetAddress: ['', [Validators.required, Validators.maxLength(200)]],
    city: ['', [Validators.required, Validators.maxLength(80)]],
    state: ['', [Validators.required, Validators.pattern(DEALER_VALIDATION.STATE_CODE)]],
    postalCode: ['', [Validators.required, Validators.pattern(DEALER_VALIDATION.POSTAL_CODE)]],
    phone: ['', [Validators.required, Validators.pattern(DEALER_VALIDATION.PHONE)]],
    generalManagerName: ['', [Validators.required, Validators.maxLength(100)]],
  });

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const raw = this.form.getRawValue();
    const dealerId = raw.dealerId.trim();
    const payload: AddRooftopRequest = {
      rooftopId: raw.rooftopId.trim().toUpperCase(),
      name: raw.name.trim(),
      streetAddress: raw.streetAddress.trim(),
      city: raw.city.trim(),
      state: raw.state.trim().toUpperCase(),
      postalCode: raw.postalCode.trim(),
      phone: raw.phone.trim(),
      generalManagerName: raw.generalManagerName.trim(),
    };

    this.submitting.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.dealerService.addRooftop(dealerId, payload).subscribe({
      next: (doc: DealerDocument) => {
        this.rooftops.set(doc.rooftops ?? []);
        this.successMessage.set(
          `Rooftop ${payload.rooftopId} added to ${doc.legalBusinessName} (${doc.id}).`
        );
        this.form.patchValue({
          rooftopId: '',
          name: '',
          streetAddress: '',
          city: '',
          state: '',
          postalCode: '',
          phone: '',
          generalManagerName: '',
        });
        this.submitting.set(false);
      },
      error: (err) => {
        this.errorMessage.set(
          err?.error?.message || err?.error?.detail || 'Failed to add rooftop branch.'
        );
        this.submitting.set(false);
      },
    });
  }
}
