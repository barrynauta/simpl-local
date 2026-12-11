import { Routes } from '@angular/router';
import { requireRealm, requireRole } from './core/auth.guards';
import { ROLE_NOTARY, ROLE_TEMPLATE_MANAGER } from './core/auth.service';
import { StartPageComponent } from './public/start-page.component';
import { AccessDeniedComponent, NotFoundComponent } from './shared/pages.component';
import { RequestListComponent } from './applicant/request-list.component';
import { RequestCreateComponent } from './applicant/request-create.component';
import { RequestDetailComponent } from './applicant/request-detail.component';
import { NotaryRequestListComponent } from './admin/notary-request-list.component';
import { NotaryRequestDetailComponent } from './admin/notary-request-detail.component';
import { TemplatesOverviewComponent } from './admin/templates-overview.component';
import { TemplateCreateComponent } from './admin/template-create.component';
import { TemplateDetailComponent } from './admin/template-detail.component';
import { MimeTypesComponent } from './admin/mime-types.component';

export const routes: Routes = [
  { path: '', pathMatch: 'full', component: StartPageComponent, title: 'Onboarding' },
  { path: 'onboarding', pathMatch: 'full', redirectTo: '' },
  { path: 'onboarding/application/info', component: StartPageComponent, title: 'Onboarding' },
  {
    path: 'onboarding/application',
    canMatch: [requireRealm('applicant')],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'onboarding-requests' },
      { path: 'onboarding-requests', component: RequestListComponent, title: 'My onboarding requests' },
      { path: 'onboarding-requests/:id', component: RequestDetailComponent, title: 'Onboarding request' },
      { path: 'create-onboarding-request', component: RequestCreateComponent, title: 'New onboarding request' },
      // Legacy URLs (D67, SIMPL-23304, SIMPL-22676 AC4).
      { path: 'request', redirectTo: 'create-onboarding-request' },
      { path: 'additional-request', redirectTo: 'onboarding-requests' },
      { path: '**', component: NotFoundComponent },
    ],
  },
  {
    path: 'onboarding/administration',
    canMatch: [requireRealm('management')],
    children: [
      {
        path: 'management',
        children: [
          { path: '', pathMatch: 'full', redirectTo: 'onboarding-procedures' },
          {
            path: 'onboarding-procedures',
            canMatch: [requireRole(ROLE_TEMPLATE_MANAGER)],
            component: TemplatesOverviewComponent,
            title: 'Onboarding procedure templates',
          },
          {
            path: 'onboarding-procedures/new/:participantTypeId',
            canMatch: [requireRole(ROLE_TEMPLATE_MANAGER)],
            component: TemplateCreateComponent,
            title: 'Define onboarding procedure',
          },
          {
            path: 'onboarding-procedures/:templateId',
            canMatch: [requireRole(ROLE_TEMPLATE_MANAGER)],
            component: TemplateDetailComponent,
            title: 'Onboarding procedure template',
          },
          {
            path: 'mime-types',
            canMatch: [requireRole(ROLE_TEMPLATE_MANAGER)],
            component: MimeTypesComponent,
            title: 'MIME types',
          },
          { path: '**', component: AccessDeniedComponent, title: 'Access denied' },
        ],
      },
      {
        path: '',
        pathMatch: 'full',
        canMatch: [requireRole(ROLE_NOTARY)],
        component: NotaryRequestListComponent,
        title: 'Onboarding requests',
      },
      {
        path: 'onboarding-requests',
        canMatch: [requireRole(ROLE_NOTARY)],
        component: NotaryRequestListComponent,
        title: 'Onboarding requests',
      },
      {
        path: 'onboarding-requests/:id',
        canMatch: [requireRole(ROLE_NOTARY)],
        component: NotaryRequestDetailComponent,
        title: 'Onboarding request',
      },
      {
        path: ':id',
        canMatch: [requireRole(ROLE_NOTARY)],
        component: NotaryRequestDetailComponent,
        title: 'Onboarding request',
      },
      { path: '**', component: AccessDeniedComponent, title: 'Access denied' },
    ],
  },
  { path: '**', component: NotFoundComponent, title: 'Page not found' },
];
