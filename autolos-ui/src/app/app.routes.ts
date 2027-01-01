import { Routes } from '@angular/router';
import {InternalShellComponent} from './layouts/internal-shell/internal-shell.component';

export const routes: Routes = [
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
      { path: '', redirectTo: 'dealers/onboard', pathMatch: 'full' },
    ]
  },
  {
    path: '',
    redirectTo: 'internal/dealers/onboard',
    pathMatch: 'full'
  },
  {
    path: '**',
    redirectTo: 'internal/dealers/onboard'
  },
];
