import { isPlatformBrowser } from '@angular/common';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { computed, inject, Injectable, PLATFORM_ID, signal } from '@angular/core';

import {
  catchError,
  defer,
  finalize,
  firstValueFrom,
  from,
  map,
  Observable,
  of,
  shareReplay,
  switchMap,
  tap,
  throwError,
} from 'rxjs';

import { environment } from '../../../../environments/environment';
import {
  AuthResponse,
  AuthSession,
  LoginRequest,
  RegisterRequest,
  Role,
  UserResponse,
} from '../models/auth.model';

@Injectable({
  providedIn: 'root',
})
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly platformId = inject(PLATFORM_ID);

  private readonly api = environment.apiUrl;

  private initialized = false;

  private refreshInFlight$: Observable<string | null> | null = null;

  private readonly sessionState = signal<AuthSession | null>(null);

  private readonly userState = signal<UserResponse | null>(null);

  readonly session = this.sessionState.asReadonly();
  readonly user = this.userState.asReadonly();

  readonly accessToken = computed(() => this.sessionState()?.accessToken ?? null);

  readonly isAuthenticated = computed(() => this.sessionState() !== null);

  readonly roles = computed(() => this.sessionState()?.roles ?? []);

  readonly isAdmin = computed(() => this.roles().includes('ADMIN'));

  private initializeCsrf(): Observable<void> {
    return this.http.get<void>(`${this.api}/auth/csrf`, { transferCache: false });
  }

  private executeRefresh(): Observable<AuthResponse> {
    const request = () =>
      this.initializeCsrf().pipe(
        switchMap(() => this.http.post<AuthResponse>(`${this.api}/auth/refresh`, null)),
      );

    return defer(() => {
      if (typeof navigator !== 'undefined' && navigator.locks) {
        return from(
          navigator.locks.request('conecta-valle-auth-refresh', { mode: 'exclusive' }, () =>
            firstValueFrom(request()),
          ),
        );
      }

      return request();
    });
  }

  login(request: LoginRequest): Observable<AuthResponse> {
    return this.waitForRefresh().pipe(
      switchMap(() => this.initializeCsrf()),
      switchMap(() => this.http.post<AuthResponse>(`${this.api}/auth/login`, request)),
      tap((response) => {
        this.userState.set(null);
        this.setSession(response);
      }),
    );
  }

  register(request: RegisterRequest): Observable<UserResponse> {
    return this.initializeCsrf().pipe(
      switchMap(() => this.http.post<UserResponse>(`${this.api}/auth/register`, request)),
    );
  }

  getCurrentUser(): Observable<UserResponse> {
    return this.http
      .get<UserResponse>(`${this.api}/users/me`, { transferCache: false })
      .pipe(tap((user) => this.userState.set(user)));
  }

  restoreSession(): Observable<boolean> {
    return this.ensureAccessToken().pipe(map((token) => token !== null));
  }

  ensureAccessToken(): Observable<string | null> {
    if (!isPlatformBrowser(this.platformId)) {
      return of(null);
    }

    if (this.refreshInFlight$) {
      return this.refreshInFlight$;
    }

    const session = this.sessionState();

    if (session && session.expiresAt > Date.now() + 30000) {
      return of(session.accessToken);
    }

    if (!session && this.initialized) {
      return of(null);
    }

    return this.refreshAccessToken();
  }

  refreshAccessToken(): Observable<string | null> {
    if (!isPlatformBrowser(this.platformId)) {
      return of(null);
    }

    if (this.refreshInFlight$) {
      return this.refreshInFlight$;
    }

    this.refreshInFlight$ = this.executeRefresh().pipe(
      tap((response) => this.setSession(response)),

      map((response) => response.accessToken),

      catchError((error: HttpErrorResponse) => {
        if (error.status === 401) {
          this.clearSession();
          return of(null);
        }

        return throwError(() => error);
      }),

      finalize(() => {
        this.refreshInFlight$ = null;
      }),

      shareReplay({
        bufferSize: 1,
        refCount: false,
      }),
    );

    return this.refreshInFlight$;
  }

  logout(): Observable<void> {
    return this.waitForRefresh().pipe(
      switchMap(() => this.initializeCsrf()),
      switchMap(() => this.http.post<void>(`${this.api}/auth/logout`, null)),
      finalize(() => this.clearSession()),
    );
  }

  logoutAll(): Observable<void> {
    return this.waitForRefresh().pipe(
      switchMap(() => this.initializeCsrf()),
      switchMap(() => this.http.post<void>(`${this.api}/auth/logout-all`, null)),
      finalize(() => this.clearSession()),
    );
  }

  hasRole(role: Role): boolean {
    return this.roles().includes(role);
  }

  private waitForRefresh(): Observable<string | null> {
    return this.refreshInFlight$?.pipe(catchError(() => of(null))) ?? of(null);
  }

  private setSession(response: AuthResponse): void {
    this.initialized = true;

    this.sessionState.set({
      accessToken: response.accessToken,
      email: response.email,
      roles: [...response.roles],
      expiresAt: Date.now() + response.expiresIn * 1000,
    });
  }

  clearSession(): void {
    this.initialized = true;
    this.sessionState.set(null);
    this.userState.set(null);
  }
}
