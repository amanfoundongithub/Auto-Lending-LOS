import { Routes } from '@angular/router';
import { roleGuard } from '../../../core/auth/role.guard';
import { DEALER_ROLES } from '../../../shared/models/auth.model';

export const COLLATERAL_ROUTES: Routes = [
  {
    path: 'valuation',
    canActivate: [
      roleGuard([
        DEALER_ROLES.DEALER_OPS,
        DEALER_ROLES.CREDIT_UNDERWRITER,
        DEALER_ROLES.RISK_MANAGER,
        DEALER_ROLES.ADMIN,
      ]),
    ],
    loadComponent: () =>
      import('./pages/vehicle-valuation/vehicle-valuation.component').then(
        (m) => m.VehicleValuationComponent
      ),
  },
  { path: '', redirectTo: 'valuation', pathMatch: 'full' },
];
