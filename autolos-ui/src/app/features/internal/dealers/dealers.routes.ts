import { Routes } from '@angular/router';
import {roleGuard} from '../../../core/auth/role.guard';
import {DEALER_ROLES} from '../../../shared/models/auth.model';

export const DEALER_ROUTES: Routes = [
  {
    path: 'onboard',
    canActivate: [
      roleGuard([
        DEALER_ROLES.DEALER_OPS,
        DEALER_ROLES.ADMIN
      ])
    ],
    loadComponent: () =>
      import('./pages/dealer-onboard/dealer-onboard.component').then(
        (m) => m.DealerOnboardComponent
      ),
  },
  {
    path: 'profile',
    canActivate: [
      roleGuard([
        DEALER_ROLES.DEALER_OPS,
        DEALER_ROLES.CREDIT_UNDERWRITER,
        DEALER_ROLES.RISK_MANAGER,
        DEALER_ROLES.SETTLEMENT_FINANCE,
        DEALER_ROLES.ADMIN,
      ]),
    ],
    loadComponent: () =>
      import('./pages/dealer-profile/dealer-profile.component').then(
        (m) => m.DealerProfileComponent
      ),
  },
  {
    path: 'rooftops',
    canActivate: [
      roleGuard([
        DEALER_ROLES.DEALER_OPS,
        DEALER_ROLES.RISK_MANAGER,
        DEALER_ROLES.ADMIN,
      ]),
    ],
    loadComponent: () =>
      import('./pages/dealer-rooftops/dealer-rooftops.component').then(
        (m) => m.DealerRooftopsComponent
      ),
  },
  {
    path: 'reserve-calculator',
    canActivate: [
      roleGuard([
        DEALER_ROLES.CREDIT_UNDERWRITER,
        DEALER_ROLES.RISK_MANAGER,
        DEALER_ROLES.ADMIN,
      ]),
    ],
    loadComponent: () =>
      import('./pages/reserve-calculator/reserve-calculator.component').then(
        (m) => m.ReserveCalculatorComponent
      ),
  },
  {
    path: 'settlement',
    canActivate: [
      roleGuard([
        DEALER_ROLES.SETTLEMENT_FINANCE,
        DEALER_ROLES.ADMIN
      ]),
    ],
    loadComponent: () =>
      import('./pages/dealer-settlement/dealer-settlement.component').then(
        (m) => m.DealerSettlementComponent
      ),
  },
  { path: '', redirectTo: 'profile', pathMatch: 'full' },
];
