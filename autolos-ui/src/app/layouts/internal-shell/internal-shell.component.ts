import {Component} from '@angular/core';
import {RouterLink, RouterLinkActive, RouterOutlet} from '@angular/router';

@Component({
  selector : 'app-internal-shell',
  standalone : true,
  imports : [
    RouterOutlet,
    RouterLink,
    RouterLinkActive
  ],
  templateUrl : './internal-shell.component.html',
  styleUrl : './internal-shell.component.scss'
})
export class InternalShellComponent {
  readonly dealerLinks = [
    { label: 'Onboard Dealer', path: '/internal/dealer/onboard' },
    { label: 'Profile & Governance', path: '/internal/dealer/profile' },
    { label: 'Rooftops', path: '/internal/dealer/rooftops' },
    { label: 'Reserve Calculator', path: '/internal/dealer/reserve-calculator' },
    { label: 'Settlement', path: '/internal/dealer/settlement' },
  ];
}
