import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import {
  FraudCaseDocument,
  FraudDisposition,
} from '../../../../../shared/models/fraud.model';
import { FraudService } from '../../fraud.service';

@Component({
  selector: 'app-fraud-queue',
  standalone: true,
  imports: [RouterLink, FormsModule, DatePipe],
  templateUrl: './fraud-queue.component.html',
  styleUrl: './fraud-queue.component.scss',
})
export class FraudQueueComponent implements OnInit {
  private readonly fraudService = inject(FraudService);

  readonly statusFilters: Array<{ label: string; value: FraudDisposition | null }> = [
    { label: 'All', value: null },
    { label: 'INVESTIGATING', value: 'INVESTIGATING' },
    { label: 'CLEAR', value: 'CLEAR' },
    { label: 'FALSE_POSITIVE', value: 'FALSE_POSITIVE' },
    { label: 'CONFIRMED_FRAUD', value: 'CONFIRMED_FRAUD' },
  ];

  readonly selectedStatus = signal<FraudDisposition | null>(null);
  readonly searchQuery = signal<string>('');
  readonly loading = signal<boolean>(false);
  readonly errorMessage = signal<string | null>(null);
  readonly cases = signal<FraudCaseDocument[]>([]);

  readonly kpis = computed(() => {
    const list = this.cases();
    return {
      total: list.length,
      investigating: list.filter((c) => c.status === 'INVESTIGATING').length,
      highRisk: list.filter((c) => c.fraudScore >= 70).length,
      confirmed: list.filter((c) => c.status === 'CONFIRMED_FRAUD').length,
    };
  });

  readonly filteredCases = computed(() => {
    const q = this.searchQuery().trim().toLowerCase();
    const list = this.cases();
    if (!q) return list;
    return list.filter(
      (c) =>
        c.caseId.toLowerCase().includes(q) ||
        c.applicationId.toLowerCase().includes(q) ||
        c.dealerId.toLowerCase().includes(q) ||
        (c.signals ?? []).some((s) => s.ruleCode.toLowerCase().includes(q))
    );
  });

  ngOnInit(): void {
    this.loadCases();
  }

  selectStatus(status: FraudDisposition | null): void {
    this.selectedStatus.set(status);
    this.loadCases();
  }

  loadCases(): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    this.fraudService.listCases(this.selectedStatus()).subscribe({
      next: (data) => {
        this.loading.set(false);
        this.cases.set(data ?? []);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(
          err?.error?.message ||
          err?.error?.detail ||
          'Failed to load fraud cases.'
        );
      },
    });
  }

  scoreBadgeClass(score: number): string {
    if (score >= 80) return 'bg-rose-600 text-white';
    if (score >= 60) return 'bg-amber-500 text-white';
    if (score >= 40) return 'bg-yellow-100 text-yellow-800 border border-yellow-200';
    return 'bg-emerald-50 text-emerald-700 border border-emerald-200';
  }

  statusBadgeClass(status: FraudDisposition): string {
    switch (status) {
      case 'INVESTIGATING':
        return 'bg-amber-50 text-amber-800 border border-amber-200';
      case 'CONFIRMED_FRAUD':
        return 'bg-rose-50 text-rose-700 border border-rose-200';
      case 'FALSE_POSITIVE':
        return 'bg-emerald-50 text-emerald-700 border border-emerald-200';
      default:
        return 'bg-slate-100 text-slate-700 border border-slate-200';
    }
  }
}
