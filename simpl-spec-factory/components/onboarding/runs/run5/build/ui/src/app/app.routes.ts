import type { Routes } from '@angular/router';
import { ROLE_MANAGER, ROLE_NOTARY, adminLandingGuard, requireRealm } from './core/guards';

const applicant = requireRealm('applicant');
const notary = requireRealm('management', [ROLE_NOTARY]);
const manager = requireRealm('management', [ROLE_MANAGER]);

export const routes: Routes = [
  { path: '', pathMatch: 'full', title: 'Onboarding', loadComponent: async () => (await import('./public/info-page.component')).InfoPageComponent },
  { path: 'onboarding/application/info', title: 'Onboarding', loadComponent: async () => (await import('./public/info-page.component')).InfoPageComponent },
  { path: 'onboarding/application', pathMatch: 'full', redirectTo: 'onboarding/application/onboarding-requests' },
  { path: 'onboarding/application/request', redirectTo: 'onboarding/application/create-onboarding-request' },
  { path: 'onboarding/application/additional-request', redirectTo: 'onboarding/application/onboarding-requests' },
  {
    path: 'onboarding/application/onboarding-requests',
    title: 'My onboarding requests',
    canActivate: [applicant],
    loadComponent: async () => (await import('./applicant/applicant-list.component')).ApplicantListComponent,
  },
  {
    path: 'onboarding/application/onboarding-requests/:id',
    title: 'Onboarding request',
    canActivate: [applicant],
    loadComponent: async () => (await import('./applicant/applicant-detail.component')).ApplicantDetailComponent,
  },
  {
    path: 'onboarding/application/create-onboarding-request',
    title: 'Create onboarding request',
    canActivate: [applicant],
    loadComponent: async () => (await import('./applicant/create-request.component')).CreateRequestComponent,
  },
  {
    path: 'onboarding/administration/management/onboarding-procedures',
    title: 'Onboarding procedures',
    canActivate: [manager],
    loadComponent: async () => (await import('./templates/templates-page.component')).TemplatesPageComponent,
  },
  {
    path: 'onboarding/administration',
    pathMatch: 'full',
    title: 'Onboarding requests',
    canActivate: [adminLandingGuard],
    loadComponent: async () => (await import('./admin/admin-list.component')).AdminListComponent,
  },
  {
    path: 'onboarding/administration/:id',
    title: 'Onboarding request',
    canActivate: [notary],
    loadComponent: async () => (await import('./admin/admin-detail.component')).AdminDetailComponent,
  },
  {
    path: 'identity-provider/onboarding-requests',
    title: 'Onboarding requests',
    canActivate: [notary],
    loadComponent: async () => (await import('./admin/admin-list.component')).AdminListComponent,
  },
  {
    path: 'identity-provider/onboarding-requests/:id',
    title: 'Onboarding request',
    canActivate: [notary],
    loadComponent: async () => (await import('./admin/admin-detail.component')).AdminDetailComponent,
  },
  { path: 'access-denied', title: 'Access denied', loadComponent: async () => (await import('./shared/access-denied.component')).AccessDeniedComponent },
  { path: '**', title: 'Page not found', loadComponent: async () => (await import('./shared/not-found.component')).NotFoundComponent },
];
