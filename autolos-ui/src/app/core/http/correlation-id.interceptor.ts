import {HttpInterceptorFn} from '@angular/common/http';

/**
 * HTTP interceptor for the UI
 * @param req
 * @param next
 */
export const correlationIdInterceptor : HttpInterceptorFn = (req, next) => {
  const correlationId = req.headers.get('X-Correlation-ID') ?? crypto.randomUUID();
  return next(req.clone({
    setHeaders: {
      'X-Correlation-ID': correlationId
    }
  }));
}
