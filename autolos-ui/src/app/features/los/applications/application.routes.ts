import { Routes } from '@angular/router';
import { roleGuard } from '../../../core/auth/role.guard';
import { DEALER_ROLES } from '../../../shared/models/auth.model';

export const APPLICATION_ROUTES: Routes = [
  {
    path: '',
    pathMatch: 'full',
    redirectTo: 'new',
  },
  {
    path: 'new',
    canActivate: [roleGuard([DEALER_ROLES.DEALER_OPS, DEALER_ROLES.ADMIN])],
    loadComponent: () =>
      import('./pages/application-draft-form/application-draft-form.component').then(
        (m) => m.ApplicationDraftFormComponent
      ),
  },
  {
    path : 'search',
    canActivate : [
      roleGuard([
        DEALER_ROLES.DEALER_OPS,
        DEALER_ROLES.ADMIN
      ])
    ],
    loadComponent : () =>
      import('./pages/application-search/application-search.component').then(
        (m) => m.ApplicationSearchComponent
      )
  },
  {
    path: ':id/edit',
    canActivate: [roleGuard([DEALER_ROLES.DEALER_OPS, DEALER_ROLES.ADMIN])],
    loadComponent: () =>
      import('./pages/application-draft-form/application-draft-form.component').then(
        (m) => m.ApplicationDraftFormComponent
      ),
  },
  {
    path: ':id',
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
      import('./pages/application-detail/application-detail.component').then(
        (m) => m.ApplicationDetailComponent
      ),
  },
];
