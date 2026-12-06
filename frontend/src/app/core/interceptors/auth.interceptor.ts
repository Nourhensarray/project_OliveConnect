import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';

import { AuthService } from '../services/auth.service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const router = inject(Router);

  const token = authService.getToken();
  const isLoginRequest = req.url.includes('/api/auth/login');
  const isPublicRequest =
    isLoginRequest ||
    (req.method === 'POST' && req.url.includes('/api/inscriptions')) ||
    (req.method === 'GET' && req.url.includes('/api/vergers/carte/publique'));

  const clonedReq =
    token && !isPublicRequest
      ? req.clone({
          setHeaders: {
            Authorization: `Bearer ${token}`,
          },
        })
      : req;

  return next(clonedReq).pipe(
    catchError((error: HttpErrorResponse) => {
      if (error.status === 401 && !isPublicRequest) {
        authService.logout(true);
      } else if (error.status === 403 && !isPublicRequest && router.url !== '/login') {
        authService.refreshMe().subscribe();
      }
      return throwError(() => error);
    }),
  );
};
