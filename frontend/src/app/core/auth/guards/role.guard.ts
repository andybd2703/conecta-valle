import { inject } from '@angular/core';

import { CanActivateFn, Router } from '@angular/router';

import { catchError, map, of } from 'rxjs';

import { Role } from '../models/auth.model';
import { AuthService } from '../services/auth.service';

export function roleGuard(...allowedRoles: Role[]): CanActivateFn {
  return () => {
    const authService = inject(AuthService);
    const router = inject(Router);

    return authService.restoreSession().pipe(
      map((authenticated) => {
        if (!authenticated) {
          return router.createUrlTree(['/login']);
        }

        const authorized = allowedRoles.some((role) => authService.hasRole(role));

        return authorized ? true : router.createUrlTree(['/']);
      }),

      catchError(() => of(router.createUrlTree(['/login']))),
    );
  };
}
