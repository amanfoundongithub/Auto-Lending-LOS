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
    { label: 'Onboard Dealer', path: '/internal/dealers/onboard' },
    { label: 'Profile & Governance', path: '/internal/dealers/profile' },
    { label: 'Rooftops', path: '/internal/dealers/rooftops' },
    { label: 'Reserve Calculator', path: '/internal/dealers/reserve-calculator' },
    { label: 'Settlement', path: '/internal/dealers/settlement' },
  ];
}
