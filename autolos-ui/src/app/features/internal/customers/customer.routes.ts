import { Routes } from '@angular/router';
import { roleGuard } from '../../../core/auth/role.guard';
import { DEALER_ROLES } from '../../../shared/models/auth.model';

export const CUSTOMER_ROUTES: Routes = [
  {
    path: '',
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
      import('./pages/customer-list/customer-list.component').then(
        (m) => m.CustomerListComponent
      ),
  },
  {
    path: 'new',
    canActivate: [
      roleGuard([
        DEALER_ROLES.DEALER_OPS,
        DEALER_ROLES.CREDIT_UNDERWRITER,
        DEALER_ROLES.ADMIN,
      ]),
    ],
    loadComponent: () =>
      import('./pages/customer-form/customer-form.component').then(
        (m) => m.CustomerFormComponent
      ),
  },
  {
    path: ':id/edit',
    canActivate: [
      roleGuard([
        DEALER_ROLES.DEALER_OPS,
        DEALER_ROLES.CREDIT_UNDERWRITER,
        DEALER_ROLES.ADMIN,
      ]),
    ],
    loadComponent: () =>
      import('./pages/customer-form/customer-form.component').then(
        (m) => m.CustomerFormComponent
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
      import('./pages/customer-detail/customer-detail.component').then(
        (m) => m.CustomerDetailComponent
      ),
  },
];
