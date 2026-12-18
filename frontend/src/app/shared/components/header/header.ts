import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { CommonModule } from '@angular/common';
import { AuthService } from '../../../core/auth/services/auth.service';

@Component({
  selector: 'app-header',
  standalone: true,
  imports: [CommonModule, RouterLink, RouterLinkActive],
  templateUrl: './header.html',
  styleUrl: './header.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Header {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly isAuthenticated = this.authService.isAuthenticated;
  protected readonly session = this.authService.session;
  protected readonly isAdmin = this.authService.isAdmin;

  protected isMenuOpen = signal(false);

  toggleMenu(): void {
    this.isMenuOpen.update(v => !v);
  }

  closeMenu(): void {
    this.isMenuOpen.set(false);
  }

  logout(): void {
    this.authService.logout();
    this.closeMenu();
    this.router.navigate(['/']);
  }

  get userInitial(): string {
    const user = this.authService.user();
    const session = this.session();
    const name = user?.firstName || session?.email || '?';
    return name.charAt(0).toUpperCase();
  }

  get displayName(): string {
    const user = this.authService.user();
    if (user?.firstName) return user.firstName;
    const session = this.session();
    if (!session) return '';
    return session.email.split('@')[0];
  }
}
