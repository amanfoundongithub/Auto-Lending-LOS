import {Component, computed, inject} from '@angular/core';
import {Router, RouterLink, RouterLinkActive, RouterOutlet} from '@angular/router';
import {DEALER_ROLES, DealerRole} from '../../shared/models/auth.model';
import {AuthService} from '../../core/auth/auth.service';

interface NavLink {
  label: string;
  path: string;
  roles: DealerRole[];
}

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

  readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  private readonly allDealerLinks: NavLink[] = [
    {
      label: 'Onboard Dealer',
      path: '/internal/dealers/onboard',
      roles: [DEALER_ROLES.DEALER_OPS, DEALER_ROLES.ADMIN],
    },
    {
      label: 'Profile & Governance',
      path: '/internal/dealers/profile',
      roles: [
        DEALER_ROLES.DEALER_OPS,
        DEALER_ROLES.CREDIT_UNDERWRITER,
        DEALER_ROLES.RISK_MANAGER,
        DEALER_ROLES.SETTLEMENT_FINANCE,
        DEALER_ROLES.ADMIN,
      ],
    },
    {
      label: 'Rooftops',
      path: '/internal/dealers/rooftops',
      roles: [
        DEALER_ROLES.DEALER_OPS,
        DEALER_ROLES.RISK_MANAGER,
        DEALER_ROLES.ADMIN,
      ],
    },
    {
      label: 'Reserve Calculator',
      path: '/internal/dealers/reserve-calculator',
      roles: [
        DEALER_ROLES.CREDIT_UNDERWRITER,
        DEALER_ROLES.RISK_MANAGER,
        DEALER_ROLES.ADMIN,
      ],
    },
    {
      label: 'Settlement',
      path: '/internal/dealers/settlement',
      roles: [DEALER_ROLES.SETTLEMENT_FINANCE, DEALER_ROLES.ADMIN],
    },
  ];

  readonly visibleDealerLinks = computed(() => {
    this.auth.currentUser();
    return this.allDealerLinks.filter((link) => this.auth.hasAnyRole(link.roles));
  });

  onLogout(): void {
    this.auth.logout().subscribe({
      next: () => this.router.navigateByUrl('/auth/login'),
      error: () => {
        this.auth.clearSession();
        this.router.navigateByUrl('/auth/login');
      },
    });
  }
}
