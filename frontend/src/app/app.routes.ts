import { Routes } from '@angular/router';

import { authGuard } from './core/auth/guards/auth.guard';
import { roleGuard } from './core/auth/guards/role.guard';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    loadComponent: () => import('./features/home/home').then((m) => m.Home),
  },
  {
    path: 'login',
    loadComponent: () => import('./features/auth/login/login').then((m) => m.Login),
  },
  {
    path: 'register',
    loadComponent: () => import('./features/auth/register/register').then((m) => m.Register),
  },
  {
    path: 'profile',
    canActivate: [authGuard],
    loadComponent: () => import('./features/auth/profile/profile').then((m) => m.Profile),
  },
  {
    path: 'admin',
    canActivate: [roleGuard('ADMIN')],
    loadComponent: () => import('./features/admin/admin').then((m) => m.Admin),
  },
  {
    path: 'publications/new',
    canActivate: [authGuard],
    loadComponent: () => import('./features/publications/pages/form/publication-form').then((m) => m.PublicationForm),
  },
  {
    path: 'publications/mine',
    canActivate: [authGuard],
    loadComponent: () => import('./features/publications/pages/mine/my-publications').then((m) => m.MyPublications),
  },
  {
    path: 'publications/:id/edit',
    canActivate: [authGuard],
    loadComponent: () => import('./features/publications/pages/form/publication-form').then((m) => m.PublicationForm),
  },
  {
    path: 'publications/:id',
    loadComponent: () => import('./features/publications/pages/detail/publication-detail').then((m) => m.PublicationDetail),
  },
  {
    path: '**',
    redirectTo: '',
  },
];
