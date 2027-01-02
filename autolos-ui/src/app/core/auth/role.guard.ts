import {CanActivateFn, Router} from '@angular/router';
import {inject} from '@angular/core';
import {AuthService} from './auth.service';

export const roleGuard = (allowedRoles : readonly string[]) : CanActivateFn => {
  return () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (!auth.isAuthenticated()) {
      return router.createUrlTree(['/auth/login']);
    }
    if (auth.hasAnyRole(allowedRoles)) {
      return true;
    }
    return router.createUrlTree(['/internal/dealers/profile']);
  };
}
