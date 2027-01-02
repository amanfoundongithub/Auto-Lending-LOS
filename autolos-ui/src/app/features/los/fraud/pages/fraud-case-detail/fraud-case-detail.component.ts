import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import {
  FormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { catchError, forkJoin, of } from 'rxjs';
import { AuthService } from '../../../../../core/auth/auth.service';
import {
  FraudAssessmentResponse,
  FraudCaseDocument,
  FraudDisposition,
} from '../../../../../shared/models/fraud.model';
import { FraudService } from '../../fraud.service';

@Component({
  selector: 'app-fraud-case-detail',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, DatePipe],
  templateUrl: './fraud-case-detail.component.html',
  styleUrl: './fraud-case-detail.component.scss',
})
export class FraudCaseDetailComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly fraudService = inject(FraudService);

  readonly caseId = signal<string>('');
  readonly applicationId = signal<string>('');
  readonly loading = signal<boolean>(false);
  readonly submitting = signal<boolean>(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  readonly assessment = signal<FraudAssessmentResponse | null>(null);
  readonly caseDoc = signal<FraudCaseDocument | null>(null);

  readonly currentDisposition = computed<FraudDisposition | null>(
    () => this.assessment()?.disposition ?? this.caseDoc()?.status ?? null
  );

  readonly isResolved = computed(() => {
    const status = this.currentDisposition();
    return status === 'FALSE_POSITIVE' || status === 'CONFIRMED_FRAUD';
  });

  readonly resolveForm = this.fb.nonNullable.group({
    resolution: ['FALSE_POSITIVE' as FraudDisposition, [Validators.required]],
    analystNotes: ['', [Validators.required]],
    blacklistEntity: [false],
  });

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('caseId') ?? '';
    const appId = this.route.snapshot.queryParamMap.get('applicationId') ?? '';
    this.caseId.set(id);
    this.applicationId.set(appId);
    this.loadCaseData();
  }

  private loadCaseData(): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    const cases$ = this.fraudService.listCases().pipe(catchError(() => of([])));
    const assessment$ = this.applicationId()
      ? this.fraudService
        .getByApplicationId(this.applicationId())
        .pipe(catchError(() => of(null)))
      : of(null);

    forkJoin({ cases: cases$, assessment: assessment$ }).subscribe({
      next: ({ cases, assessment }) => {
        const match = cases.find((c) => c.caseId === this.caseId()) ?? null;
        this.caseDoc.set(match);

        if (assessment) {
          this.assessment.set(assessment);
          this.loading.set(false);
        } else if (match?.applicationId) {
          this.applicationId.set(match.applicationId);
          this.fraudService.getByApplicationId(match.applicationId).subscribe({
            next: (res) => {
              this.assessment.set(res);
              this.loading.set(false);
            },
            error: () => this.loading.set(false),
          });
        } else {
          this.loading.set(false);
        }
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(
          err?.error?.message || 'Failed to load fraud case details.'
        );
      },
    });
  }

  onResolve(): void {
    if (this.resolveForm.invalid) {
      this.resolveForm.markAllAsTouched();
      this.errorMessage.set(
        'Please select a resolution and enter analyst notes.'
      );
      return;
    }

    const raw = this.resolveForm.getRawValue();
    const user = this.auth.currentUser() as Record<string, any> | null;
    const analystId = user?.['userId'] || user?.['email'] || 'SYSTEM';

    this.submitting.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.fraudService
      .resolveCase(
        this.caseId(),
        {
          resolution: raw.resolution,
          analystNotes: raw.analystNotes.trim(),
          blacklistEntity: raw.blacklistEntity,
        },
        analystId
      )
      .subscribe({
        next: (updated) => {
          this.submitting.set(false);
          this.assessment.set(updated);
          this.caseDoc.update((prev) =>
            prev
              ? {
                ...prev,
                status: updated.disposition,
                resolvedByUserId: analystId,
                analystNotes: raw.analystNotes.trim(),
                entityBlacklisted: raw.blacklistEntity,
                resolvedAt: new Date().toISOString(),
              }
              : prev
          );
          this.successMessage.set(
            `Case ${this.caseId()} resolved as ${updated.disposition}.`
          );
        },
        error: (err) => {
          this.submitting.set(false);
          this.errorMessage.set(
            err?.error?.message ||
            err?.error?.detail ||
            'Failed to resolve fraud case.'
          );
        },
      });
  }
}
