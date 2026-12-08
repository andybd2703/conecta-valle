import { inject } from '@angular/core';

import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';

import { catchError, of, switchMap, throwError } from 'rxjs';

import { AuthService } from '../services/auth.service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const path = req.url.split('?')[0];

  const protectedEndpoints = [
    '/api/v1/users/me',
    '/api/v1/auth/logout-all',
    '/api/v1/admin/access',
  ];

  if (!protectedEndpoints.includes(path)) {
    return next(req);
  }

  const authService = inject(AuthService);

  return authService.ensureAccessToken().pipe(
    switchMap((token) => {
      const authenticatedRequest = token
        ? req.clone({
            setHeaders: {
              Authorization: `Bearer ${token}`,
            },
          })
        : req;

      return next(authenticatedRequest).pipe(
        catchError((error: HttpErrorResponse) => {
          if (
            error.status !== 401 ||
            !token ||
            !authService.isAuthenticated() ||
            req.method !== 'GET'
          ) {
            return throwError(() => error);
          }

          const currentToken = authService.accessToken();

          const refresh$ =
            currentToken && currentToken !== token
              ? of(currentToken)
              : authService.refreshAccessToken();

          return refresh$.pipe(
            switchMap((newToken) => {
              if (!newToken) {
                return throwError(() => error);
              }

              return next(
                req.clone({
                  setHeaders: {
                    Authorization: `Bearer ${newToken}`,
                  },
                }),
              );
            }),
          );
        }),
      );
    }),
  );
};
