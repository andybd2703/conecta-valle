import { afterNextRender, Component, DestroyRef, inject } from '@angular/core';

import { RouterOutlet } from '@angular/router';

import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

import { Header } from './shared/components/header/header';
import { AuthService } from './core/auth/services/auth.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, Header],
  templateUrl: './app.html',
})
export class App {
  private readonly authService = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);

  currentYear = new Date().getFullYear();

  constructor() {
    afterNextRender(() => {
      this.authService
        .restoreSession()
        .pipe(takeUntilDestroyed(this.destroyRef))
        .subscribe({
          error: () => {
            console.warn('No fue posible recuperar la sesión.');
          },
        });
    });
  }
}
