import { Routes } from '@angular/router';
import { authGuard, guestGuard } from './auth/auth.guard';

export const routes: Routes = [
  {
    path: 'connexion',
    title: 'Connexion | Suivi de candidatures',
    canActivate: [guestGuard],
    data: { mode: 'login' },
    loadComponent: () => import('./auth/auth-page').then((m) => m.AuthPage),
  },
  {
    path: 'inscription',
    title: 'Créer un compte | Suivi de candidatures',
    canActivate: [guestGuard],
    data: { mode: 'register' },
    loadComponent: () => import('./auth/auth-page').then((m) => m.AuthPage),
  },
  {
    path: 'candidatures',
    canActivate: [authGuard],
    children: [
      {
        path: '',
        title: 'Tableau | Suivi de candidatures',
        data: { view: 'board' },
        loadComponent: () =>
          import('./applications/applications-page').then((m) => m.ApplicationsPage),
      },
      {
        path: 'liste',
        title: 'Liste | Suivi de candidatures',
        data: { view: 'list' },
        loadComponent: () =>
          import('./applications/applications-page').then((m) => m.ApplicationsPage),
      },
      {
        path: 'emails',
        title: 'E-mails | Suivi de candidatures',
        loadComponent: () => import('./email-import/email-import').then((m) => m.EmailImport),
      },
      {
        path: 'parametres',
        title: 'Paramètres | Suivi de candidatures',
        loadComponent: () => import('./mailbox/mailbox-settings').then((m) => m.MailboxSettings),
      },
      {
        path: 'nouvelle',
        title: 'Nouvelle candidature',
        loadComponent: () =>
          import('./applications/application-form').then((m) => m.ApplicationForm),
      },
      {
        path: ':id',
        title: 'Modifier la candidature',
        loadComponent: () =>
          import('./applications/application-form').then((m) => m.ApplicationForm),
      },
    ],
  },
  { path: '**', redirectTo: 'candidatures' },
];
