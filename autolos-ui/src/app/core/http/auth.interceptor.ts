import {HttpErrorResponse, HttpHandlerFn, HttpInterceptorFn, HttpRequest} from '@angular/common/http';
import {inject} from '@angular/core';
import {AuthService} from '../auth/auth.service';
import {BehaviorSubject, catchError, filter, switchMap, take, throwError} from 'rxjs';
import {Router} from '@angular/router';

const PUBLIC_IAM_PATHS = [
  '/api/v1/iam/login',
  '/api/v1/iam/refresh',
  '/api/v1/iam/magic-link/exchange',
];

let isRefreshing = false;
const refreshTokenSubject = new BehaviorSubject<string | null>(null);

export const authInterceptor : HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  const isPublic = PUBLIC_IAM_PATHS.some((path) => req.url.includes(path));
  if (isPublic || !req.url.includes('/api/')) {
    return next(req);
  }

  const token = auth.getAccessToken();
  const authReq = token ? addBearerToken(req, token) : req;

  return next(authReq).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse && error.status === 401) {
        return handle401Error(authReq, next, auth, router);
      }
      return throwError(() => error);
    })
  );
}

function handle401Error(
  req: HttpRequest<unknown>,
  next: HttpHandlerFn,
  auth: AuthService,
  router: Router
) {
  const refreshToken = auth.getRefreshToken();
  if (!refreshToken) {
    auth.clearSession();
    router.navigateByUrl('/auth/login');
    return throwError(() => new Error('Session expired. No refresh token available.'));
  }

  if (isRefreshing) {
    return refreshTokenSubject.pipe(
      filter((token): token is string => token !== null),
      take(1),
      switchMap((newToken) => next(addBearerToken(req, newToken)))
    );
  }

  isRefreshing = true;
  refreshTokenSubject.next(null);

  return auth.refresh().pipe(
    switchMap((res) => {
      isRefreshing = false;
      refreshTokenSubject.next(res.accessToken);
      return next(addBearerToken(req, res.accessToken));
    }),
    catchError((refreshError) => {
      isRefreshing = false;
      refreshTokenSubject.next(null);
      auth.clearSession();
      router.navigateByUrl('/auth/login');
      return throwError(() => refreshError);
    })
  );
}

function addBearerToken(
  req: HttpRequest<unknown>,
  token: string
): HttpRequest<unknown> {
  return req.clone({
    setHeaders: {
      Authorization: `Bearer ${token}`,
    },
  });
}
