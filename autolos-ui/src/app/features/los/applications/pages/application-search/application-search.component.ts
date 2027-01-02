import { CurrencyPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApplicationService } from '../../application.service';

@Component({
  selector: 'app-application-search',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, CurrencyPipe],
  templateUrl: './application-search.component.html',
  styleUrl: './application-search.component.scss',
})
export class ApplicationSearchComponent {
  private readonly applicationService = inject(ApplicationService);
  private readonly router = inject(Router);

  readonly searchControl = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required],
  });

  readonly searching = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly result = signal<any | null>(null);
  readonly recentIds = signal<string[]>([]);

  onSearch(overrideId?: string): void {
    const id = (overrideId ?? this.searchControl.value).trim();
    if (!id) {
      this.errorMessage.set('Please enter an Application ID to search.');
      return;
    }

    if (overrideId) {
      this.searchControl.setValue(id);
    }

    this.searching.set(true);
    this.errorMessage.set(null);
    this.result.set(null);

    this.applicationService.getById(id).subscribe({
      next: (app) => {
        this.searching.set(false);
        this.result.set(app);
        this.recentIds.update((list) =>
          [id, ...list.filter((item) => item !== id)].slice(0, 5)
        );
      },
      error: (err) => {
        this.searching.set(false);
        this.errorMessage.set(
          err?.status === 404
            ? `No application found with ID "${id}".`
            : err?.error?.message ||
            err?.error?.detail ||
            `Failed to fetch application "${id}".`
        );
      },
    });
  }

  openDetail(id?: string): void {
    const target = id || this.result()?.applicationId || this.result()?.id;
    if (!target) return;
    this.router.navigate(['/los/applications', target]);
  }

  openEdit(id?: string): void {
    const target = id || this.result()?.applicationId || this.result()?.id;
    if (!target) return;
    this.router.navigate(['/los/applications', target, 'edit']);
  }

  clearSearch(): void {
    this.searchControl.setValue('');
    this.result.set(null);
    this.errorMessage.set(null);
  }
}
