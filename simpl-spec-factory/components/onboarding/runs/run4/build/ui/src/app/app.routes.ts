import { Routes } from '@angular/router';
import { ROLE_APPLICANT, ROLE_MANAGER, ROLE_NOTARY } from './core/auth.service';
import { landingGuard, redirectGuard, roleGuard, startPageGuard } from './core/guards';
import { APPLICANT_CREATE, APPLICANT_LIST } from './core/domain';

const applicant = roleGuard(ROLE_APPLICANT, 'applicant');
const notary = roleGuard(ROLE_NOTARY, 'management');
const manager = roleGuard(ROLE_MANAGER, 'management');

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    canActivate: [startPageGuard],
    loadComponent: () => import('./pages/public/start-page').then((m) => m.StartPage),
  },
  // The public onboarding page of the stories (SIMPL-22676, SIMPL-23304).
  {
    path: 'onboarding/application/info',
    canActivate: [startPageGuard],
    loadComponent: () => import('./pages/public/start-page').then((m) => m.StartPage),
  },
  { path: 'landing', canActivate: [landingGuard], children: [] },
  {
    path: 'access-denied',
    loadComponent: () => import('./pages/public/access-denied').then((m) => m.AccessDeniedPage),
  },

  // Applicant pages (role APPLICANT, login in realm onboarding).
  {
    path: 'onboarding/application/onboarding-requests',
    canActivate: [applicant],
    loadComponent: () => import('./pages/applicant/request-list').then((m) => m.ApplicantRequestListPage),
  },
  {
    path: 'onboarding/application/onboarding-requests/:id',
    canActivate: [applicant],
    loadComponent: () => import('./pages/applicant/request-detail').then((m) => m.ApplicantRequestDetailPage),
  },
  {
    path: 'onboarding/onboarding-requests/:id',
    canActivate: [applicant],
    loadComponent: () => import('./pages/applicant/request-detail').then((m) => m.ApplicantRequestDetailPage),
  },
  {
    path: 'onboarding/application/create-onboarding-request',
    canActivate: [applicant],
    loadComponent: () => import('./pages/applicant/request-create').then((m) => m.ApplicantRequestCreatePage),
  },
  // Legacy pages (D67 settled: application/request goes to the creation page; SIMPL-22676/AC4).
  // A guard (not redirectTo) so that a visitor without a session is sent to the Keycloak login first.
  { path: 'onboarding/application/request', canActivate: [applicant, redirectGuard(APPLICANT_CREATE)], children: [] },
  { path: 'onboarding/application/additional-request', canActivate: [applicant, redirectGuard(APPLICANT_LIST)], children: [] },

  // Template manager pages (role T2IAA_M, login in realm authority).
  {
    path: 'onboarding/administration/management/onboarding-procedures',
    canActivate: [manager],
    loadComponent: () => import('./pages/manager/template-list').then((m) => m.TemplateListPage),
  },
  {
    path: 'onboarding/administration/management/onboarding-procedures/new',
    canActivate: [manager],
    loadComponent: () => import('./pages/manager/template-detail').then((m) => m.TemplateDetailPage),
  },
  {
    path: 'onboarding/administration/management/onboarding-procedures/:id',
    canActivate: [manager],
    loadComponent: () => import('./pages/manager/template-detail').then((m) => m.TemplateDetailPage),
  },
  {
    path: 'onboarding/administration/management/mime-types',
    canActivate: [manager],
    loadComponent: () => import('./pages/manager/mime-types').then((m) => m.MimeTypesPage),
  },

  // Notary pages (role NOTARY, login in realm authority).
  {
    path: 'onboarding/administration',
    pathMatch: 'full',
    canActivate: [notary],
    loadComponent: () => import('./pages/notary/request-list').then((m) => m.NotaryRequestListPage),
  },
  {
    path: 'onboarding/administration/onboarding-requests/:id',
    canActivate: [notary],
    loadComponent: () => import('./pages/notary/request-detail').then((m) => m.NotaryRequestDetailPage),
  },
  {
    path: 'onboarding/administration/:id',
    canActivate: [notary],
    loadComponent: () => import('./pages/notary/request-detail').then((m) => m.NotaryRequestDetailPage),
  },
  {
    path: 'identity-provider/onboarding-requests/:id',
    canActivate: [notary],
    loadComponent: () => import('./pages/notary/request-detail').then((m) => m.NotaryRequestDetailPage),
  },
  {
    path: '**',
    loadComponent: () => import('./pages/public/not-found').then((m) => m.NotFoundPage),
  },
];
