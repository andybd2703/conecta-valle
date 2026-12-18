import { RenderMode, ServerRoute } from '@angular/ssr';

export const serverRoutes: ServerRoute[] = [
  {
    path: 'profile',
    renderMode: RenderMode.Client,
  },
  {
    path: 'login',
    renderMode: RenderMode.Client,
  },
  {
    path: 'register',
    renderMode: RenderMode.Client,
  },
  {
    path: 'admin',
    renderMode: RenderMode.Client,
  },
  {
    path: 'publications/new',
    renderMode: RenderMode.Client,
  },
  {
    path: 'publications/mine',
    renderMode: RenderMode.Client,
  },
  {
    path: 'publications/:id/edit',
    renderMode: RenderMode.Client,
  },
  {
    path: 'publications/:id',
    renderMode: RenderMode.Client,
  },
  {
    path: '**',
    renderMode: RenderMode.Prerender,
  },
];
