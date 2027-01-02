import {Component, input} from '@angular/core';

@Component({
  selector : 'app-kpi-card',
  standalone : true,
  templateUrl : './kpi-card.component.html',
  styleUrl : './kpi-card.component.scss',
})
export class KpiCardComponent {
  readonly title = input.required<string>();
  readonly value = input.required<string | number>();
  readonly subtext = input<string>();
}
