import {
  afterNextRender,
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  inject,
  signal,
} from '@angular/core';

import { Router, RouterLink } from '@angular/router';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';

import { AuthService } from '../../../core/auth/services/auth.service';
import { extractApiError } from '../../../core/http/api-error';

@Component({
  selector: 'app-profile',
  imports: [RouterLink, DatePipe],
  templateUrl: './profile.html',
  styleUrl: './profile.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Profile {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly user = this.authService.user;
  protected readonly loading = signal(true);
  protected readonly busy = signal(false);
  protected readonly error = signal('');

  constructor() {
    afterNextRender(() => this.loadProfile());
  }

  private loadProfile(): void {
    if (!this.authService.isAuthenticated()) {
      this.loading.set(false);
      return;
    }

    this.authService
      .getCurrentUser()
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loading.set(false)),
      )
      .subscribe({
        error: (error: unknown) => {
          if (error instanceof HttpErrorResponse && error.status === 401) {
            this.authService.clearSession();
          }

          const apiError = extractApiError(error);
          this.error.set(apiError.message);
        },
      });
  }

  protected logout(all = false): void {
    if (this.busy()) return;

    this.busy.set(true);
    this.error.set('');

    const request = all ? this.authService.logoutAll() : this.authService.logout();

    request
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.busy.set(false)),
      )
      .subscribe({
        next: () => {
          void this.router.navigate(['/login']);
        },
        error: (error: unknown) => {
          const apiError = extractApiError(error);
          this.error.set(apiError.message);
        },
      });
  }
}
