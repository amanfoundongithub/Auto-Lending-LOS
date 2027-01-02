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
  { path: '', redirectTo: 'users', pathMatch: 'full' },
];
