import { Routes } from '@angular/router';

export const DEALER_ROUTES: Routes = [
  {
    path: 'onboard',
    loadComponent: () =>
      import('./pages/dealer-onboard/dealer-onboard.component').then(
        (m) => m.DealerOnboardComponent
      ),
  },
  {
    path: 'profile',
    loadComponent: () =>
      import('./pages/dealer-profile/dealer-profile.component').then(
        (m) => m.DealerProfileComponent
      ),
  },
  {
    path: 'rooftops',
    loadComponent: () =>
      import('./pages/dealer-rooftops/dealer-rooftops.component').then(
        (m) => m.DealerRooftopsComponent
      ),
  },
  {
    path: 'reserve-calculator',
    loadComponent: () =>
      import('./pages/reserve-calculator/reserve-calculator.component').then(
        (m) => m.ReserveCalculatorComponent
      ),
  },
  {
    path: 'settlement',
    loadComponent: () =>
      import('./pages/dealer-settlement/dealer-settlement.component').then(
        (m) => m.DealerSettlementComponent
      ),
  },
  { path: '', redirectTo: 'onboard', pathMatch: 'full' },
];
