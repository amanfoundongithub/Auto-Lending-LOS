import {HttpInterceptorFn} from '@angular/common/http';
import {inject} from '@angular/core';
import {AuthService} from '../auth/auth.service';

const PUBLIC_IAM_PATHS = [
  '/api/v1/iam/login',
  '/api/v1/iam/refresh',
  '/api/v1/iam/magic-link/exchange',
];

export const authInterceptor : HttpInterceptorFn = (req, next) => {
  const isPublic = PUBLIC_IAM_PATHS.some((path) => req.url.includes(path));
  if (isPublic || !req.url.includes('/api/')) {
    return next(req);
  }

  const token = inject(AuthService).getAccessToken();
  if (!token) {
    return next(req);
  }

  const authReq = req.clone({
    setHeaders: {
      Authorization: `Bearer ${token}`,
    },
  });

  return next(authReq);
}
