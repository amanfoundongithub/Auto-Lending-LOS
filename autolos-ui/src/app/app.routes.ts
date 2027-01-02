import { Routes } from '@angular/router';
import {InternalShellComponent} from './layouts/internal-shell/internal-shell.component';
import {LosShellComponent} from './layouts/los-shell/los-shell.component';

export const routes: Routes = [
  {
    path: 'auth/login',
    loadComponent: () =>
      import('./features/auth/pages/login/login.component').then(
        (m) => m.LoginComponent
      ),
  },
  {
    path : 'internal',
    component : InternalShellComponent,
    children : [
      {
        path : 'dealer',
        loadChildren: () =>
          import('./features/internal/dealers/dealers.routes').then(
            (m) => m.DEALER_ROUTES
          ),
      },
      {
        path: 'iam',
        loadChildren: () =>
          import('./features/internal/iam/iam.routes').then((m) => m.IAM_ROUTES),
      },
      {
        path: 'credit',
        loadChildren: () =>
          import('./features/internal/credit/credit.routes').then(
            (m) => m.CREDIT_ROUTES
          ),
      },
      {
        path: 'collateral',
        loadChildren: () =>
          import('./features/internal/collateral/collateral.routes').then(
            (m) => m.COLLATERAL_ROUTES
          ),
      },
      {
        path: 'customers',
        loadChildren: () =>
          import('./features/internal/customers/customer.routes').then(
            (m) => m.CUSTOMER_ROUTES
          ),
      },
      { path: '', redirectTo: 'dealer/onboard', pathMatch: 'full' },
    ]
  },
  {
    path: 'los',
    component: LosShellComponent,
    children: [
      {
        path: 'applications',
        loadChildren : () =>
          import('./features/los/applications/application.routes').then(
            (m) => m.APPLICATION_ROUTES
          )
      },
      {
        path : 'fraud',
        loadChildren : () =>
          import('./features/los/fraud/fraud.routes').then(
            (m) => m.FRAUD_ROUTES
          )
      },
      { path: '', redirectTo: 'applications', pathMatch: 'full' },
    ],
  },
  {
    path: '',
    redirectTo: 'internal/dealer/onboard',
    pathMatch: 'full'
  },
  {
    path: '**',
    redirectTo: 'internal/dealer/onboard'
  },
];
