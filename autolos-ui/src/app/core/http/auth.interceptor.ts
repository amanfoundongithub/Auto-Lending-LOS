import {HttpInterceptorFn} from '@angular/common/http';

/**
 * HTTP interceptor for auth token attachment
 *
 * @param req
 * @param next
 */
export const authInterceptor : HttpInterceptorFn = (req, next) => {
  const token = localStorage.getItem('autolos_token');
  if (!token) return next(req);
  return next(
    req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
  );
}
