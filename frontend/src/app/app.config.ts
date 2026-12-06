import { provideHttpClient, withInterceptors } from '@angular/common/http';
import {
  ApplicationConfig,
  inject,
  provideAppInitializer,
  provideBrowserGlobalErrorListeners,
} from '@angular/core';
import { provideRouter } from '@angular/router';
import { apiUrlInterceptor } from './core/interceptors/api-url.interceptor';
import { routes } from './app.routes';
import { authInterceptor } from './core/interceptors/auth.interceptor';
import { AuthService } from './core/services/auth.service';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    provideHttpClient(
  withInterceptors([apiUrlInterceptor, authInterceptor])
),
    provideAppInitializer(() => {
      const authService = inject(AuthService);
      return authService.refreshMe();
    }),
  ],
};
