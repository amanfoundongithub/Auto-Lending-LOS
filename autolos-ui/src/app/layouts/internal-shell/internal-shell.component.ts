import {Component} from '@angular/core';

@Component({
  selector : 'app-internal-shell',
  standalone : true,
  templateUrl : './internal-shell.component.html',
  styleUrl : './internal-shell.component.scss'
})
export class InternalShellComponent {
  readonly dealerLinks = [
    { label: 'Onboard Dealer', path: '/internal/dealers/onboard' },
    { label: 'Profile & Governance', path: '/internal/dealers/profile' },
    { label: 'Rooftops', path: '/internal/dealers/rooftops' },
    { label: 'Reserve Calculator', path: '/internal/dealers/reserve-calculator' },
    { label: 'Settlement', path: '/internal/dealers/settlement' },
  ];
}
