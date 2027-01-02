import { Routes } from '@angular/router';
import { roleGuard } from '../../../core/auth/role.guard';
import { DEALER_ROLES } from '../../../shared/models/auth.model';

export const CREDIT_ROUTES: Routes = [
  {
    path: 'bureau-pull',
    canActivate: [
      roleGuard([
        DEALER_ROLES.CREDIT_UNDERWRITER,
        DEALER_ROLES.RISK_MANAGER,
        DEALER_ROLES.ADMIN,
      ]),
    ],
    loadComponent: () =>
      import('./pages/bureau-pull/bureau-pull.component').then(
        (m) => m.BureauPullComponent
      ),
  },
  { path: '', redirectTo: 'bureau-pull', pathMatch: 'full' },
];
