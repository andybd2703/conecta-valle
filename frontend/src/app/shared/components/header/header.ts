import { ChangeDetectionStrategy, Component, inject } from '@angular/core';

import { RouterLink, RouterLinkActive } from '@angular/router';

import { AuthService } from '../../../core/auth/services/auth.service';

@Component({
  selector: 'app-header',
  imports: [RouterLink, RouterLinkActive],
  templateUrl: './header.html',
  styleUrl: './header.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Header {
  private readonly authService = inject(AuthService);

  protected readonly isAuthenticated = this.authService.isAuthenticated;

  protected readonly session = this.authService.session;

  protected readonly isAdmin = this.authService.isAdmin;
}
