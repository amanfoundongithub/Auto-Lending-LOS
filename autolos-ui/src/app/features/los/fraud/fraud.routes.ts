import { Routes } from '@angular/router';
import { roleGuard } from '../../../core/auth/role.guard';
import { DEALER_ROLES } from '../../../shared/models/auth.model';

export const FRAUD_ROUTES: Routes = [
  {
    path: '',
    pathMatch: 'full',
    redirectTo: 'cases',
  },
  {
    path: 'cases',
    canActivate: [roleGuard([DEALER_ROLES.DEALER_OPS, DEALER_ROLES.ADMIN])],
    loadComponent: () =>
      import('./pages/fraud-queue/fraud-queue.component').then(
        (m) => m.FraudQueueComponent
      ),
  },
  {
    path : 'cases/:caseId',
    canActivate : [
      roleGuard([
        DEALER_ROLES.DEALER_OPS,
        DEALER_ROLES.ADMIN
      ])
    ],
    loadComponent : () =>
      import('./pages/fraud-case-detail/fraud-case-detail.component').then(
        (m) => m.FraudCaseDetailComponent
      )
  },
  {
    path : 'evaluate',
    canActivate : [
      roleGuard([
        DEALER_ROLES.ADMIN,
        DEALER_ROLES.DEALER_OPS
      ])
    ],
    loadComponent : () =>
      import('./pages/fraud-evaluate/fraud-evaluate.component').then(
        (m) => m.FraudEvaluateComponent
      )
  }
];
