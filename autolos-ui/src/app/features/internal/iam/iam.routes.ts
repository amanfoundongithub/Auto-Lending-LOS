import { Routes } from '@angular/router';
import { roleGuard } from '../../../core/auth/role.guard';
import { DEALER_ROLES } from '../../../shared/models/auth.model';

export const IAM_ROUTES: Routes = [
  {
    path: 'users',
    canActivate: [roleGuard([DEALER_ROLES.ADMIN])],
    loadComponent: () =>
      import('./pages/user-list/user-list.component').then(
        (m) => m.UserListComponent
      ),
  },
  {
    path: 'users/new',
    canActivate: [roleGuard([DEALER_ROLES.ADMIN])],
    loadComponent: () =>
      import('./pages/create-user/create-user.component').then(
        (m) => m.CreateUserComponent
      ),
  },
  {
    path: 'users/:userId/access',
    canActivate: [roleGuard([DEALER_ROLES.ADMIN])],
    loadComponent: () =>
      import('./pages/user-access/user-access.component').then(
        (m) => m.UserAccessComponent
      ),
  },
  {
    path: 'security/password',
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
      import('./pages/change-password/change-password.component').then(
        (m) => m.ChangePasswordComponent
      ),
  },
  { path: '', redirectTo: 'users', pathMatch: 'full' },
];
