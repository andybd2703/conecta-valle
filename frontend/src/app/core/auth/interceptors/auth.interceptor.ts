import { inject } from '@angular/core';

import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';

import { catchError, of, switchMap, throwError } from 'rxjs';

import { AuthService } from '../services/auth.service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const path = req.url.split('?')[0];
  const authService = inject(AuthService);

  // 1. Añade withCredentials: true a todas las peticiones hacia /api/**
  let request = req;
  if (path.includes('/api/')) {
    request = req.clone({ withCredentials: true });
  }

  // Definición de rutas protegidas
  const isMe = path === '/api/v1/users/me';
  const isLogoutAll = path === '/api/v1/auth/logout-all';
  const isAdmin = path.startsWith('/api/v1/admin/');
  const isMyPublications = path.startsWith('/api/v1/publications/mine/');
  const isPublicationMutation =
    path.startsWith('/api/v1/publications/') &&
    ['POST', 'PUT', 'PATCH', 'DELETE'].includes(req.method);

  const isProtectedRoute =
    isMe || isLogoutAll || isAdmin || isMyPublications || isPublicationMutation;

  // GET /api/v1/publications/{id} (detalle público) - opcional si existe sesión activa
  const isPublicationDetail =
    req.method === 'GET' &&
    path.startsWith('/api/v1/publications/') &&
    !path.startsWith('/api/v1/publications/mine/') &&
    path.split('/').length === 5;

  if (isProtectedRoute) {
    return authService.ensureAccessToken().pipe(
      switchMap((token) => {
        const authenticatedRequest = token
          ? request.clone({
              setHeaders: {
                Authorization: `Bearer ${token}`,
              },
            })
          : request;

        return next(authenticatedRequest).pipe(
          catchError((error: HttpErrorResponse) => {
            // Habilita la renovación silenciosa con POST /api/v1/auth/refresh ante un 401 en cualquier método HTTP protegido
            if (error.status === 401 && authService.isAuthenticated()) {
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
                    request.clone({
                      setHeaders: {
                        Authorization: `Bearer ${newToken}`,
                      },
                    }),
                  );
                }),
              );
            }

            return throwError(() => error);
          }),
        );
      }),
    );
  }

  if (isPublicationDetail) {
    const token = authService.accessToken();
    if (token) {
      request = request.clone({
        setHeaders: {
          Authorization: `Bearer ${token}`,
        },
      });
    }
  }

  return next(request);
};
