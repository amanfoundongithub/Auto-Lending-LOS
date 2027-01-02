import {Component, computed, input} from '@angular/core';

@Component({
  selector:  'app-status-badge',
  standalone : true,
  templateUrl : './status-badge.component.html',
  styleUrl : './status-badge.component.scss'
})
export class StatusBadgeComponent {

  readonly label = input.required<string>();
  readonly variant = input<'success' | 'warning' | 'danger' | 'info' | 'neutral'>('neutral');

  readonly badgeClasses = computed(() => {
    const base = 'inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold tracking-wide';
    const styles: Record<string, string> = {
      success: 'bg-brand-emerald-light text-brand-emerald-text',
      warning: 'bg-brand-amber-light text-brand-amber-text',
      danger: 'bg-rose-100 text-rose-800',
      info: 'bg-brand-indigo-light text-brand-indigo-dark',
      neutral: 'bg-slate-100 text-slate-700',
    };
    return `${base} ${styles[this.variant()]}`;
  });

}
