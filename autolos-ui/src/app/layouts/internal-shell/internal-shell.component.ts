import { Component, computed, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { DEALER_ROLES, DealerRole } from '../../shared/models/auth.model';
import { AuthService } from '../../core/auth/auth.service';

interface NavLink {
  label: string;
  path: string;
  roles: DealerRole[];
}

@Component({
  selector: 'app-internal-shell',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './internal-shell.component.html',
  styleUrl: './internal-shell.component.scss',
})
export class InternalShellComponent {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  private readonly allDealerLinks: NavLink[] = [
    {
      label: 'Onboard Dealer',
      path: '/internal/dealer/onboard',
      roles: [DEALER_ROLES.DEALER_OPS, DEALER_ROLES.ADMIN],
    },
    {
      label: 'Profile & Governance',
      path: '/internal/dealer/profile',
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
      path: '/internal/dealer/rooftops',
      roles: [
        DEALER_ROLES.DEALER_OPS,
        DEALER_ROLES.RISK_MANAGER,
        DEALER_ROLES.ADMIN,
      ],
    },
    {
      label: 'Reserve Calculator',
      path: '/internal/dealer/reserve-calculator',
      roles: [
        DEALER_ROLES.CREDIT_UNDERWRITER,
        DEALER_ROLES.RISK_MANAGER,
        DEALER_ROLES.ADMIN,
      ],
    },
    {
      label: 'Settlement',
      path: '/internal/dealer/settlement',
      roles: [DEALER_ROLES.SETTLEMENT_FINANCE, DEALER_ROLES.ADMIN],
    },
  ];

  readonly visibleDealerLinks = computed(() => {
    this.auth.currentUser();
    return this.allDealerLinks.filter((link) => this.auth.hasAnyRole(link.roles));
  });

  readonly canManageIam = computed(() => {
    this.auth.currentUser();
    return this.auth.hasAnyRole([DEALER_ROLES.ADMIN]);
  });

  readonly canViewCredit = computed(() => {
    this.auth.currentUser();
    return this.auth.hasAnyRole([
      DEALER_ROLES.CREDIT_UNDERWRITER,
      DEALER_ROLES.RISK_MANAGER,
      DEALER_ROLES.ADMIN,
    ]);
  });

  readonly canViewCollateral = computed(() => {
    this.auth.currentUser();
    return this.auth.hasAnyRole([
      DEALER_ROLES.DEALER_OPS,
      DEALER_ROLES.CREDIT_UNDERWRITER,
      DEALER_ROLES.RISK_MANAGER,
      DEALER_ROLES.ADMIN,
    ]);
  });

  readonly canViewCustomers = computed(() => {
    this.auth.currentUser();
    return this.auth.hasAnyRole([
      DEALER_ROLES.DEALER_OPS,
      DEALER_ROLES.CREDIT_UNDERWRITER,
      DEALER_ROLES.RISK_MANAGER,
      DEALER_ROLES.SETTLEMENT_FINANCE,
      DEALER_ROLES.ADMIN,
    ]);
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
