import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter } from '@angular/router';

import { routes } from './app.routes';
import { provideClientHydration, withEventReplay } from '@angular/platform-browser';
import {provideHttpClient, withFetch, withInterceptors} from '@angular/common/http';
import {correlationIdInterceptor} from './core/http/correlation-id.interceptor';
import {authInterceptor} from './core/http/auth.interceptor';

export const appConfig: ApplicationConfig = {
  providers: [
    provideRouter(routes),
    provideHttpClient(
      withFetch(),
      withInterceptors([
      correlationIdInterceptor,
      authInterceptor
    ])),
    provideBrowserGlobalErrorListeners(),
    provideClientHydration(withEventReplay())
  ]
};
