import { createRouter, createWebHistory } from 'vue-router'
import { hasRole } from './auth'

export const APPLICANT_HOME = '/onboarding/application/onboarding-requests'

/** Role guard (D27): admin pages need NOTARY or T2IAA_M, otherwise 'Access denied'. */
const requireRole = (role: string) => () => (hasRole(role) ? true : { name: 'access-denied' })

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      redirect: () =>
        hasRole('NOTARY')
          ? '/onboarding/management/onboarding-requests'
          : hasRole('T2IAA_M')
            ? '/onboarding/administration/templates'
            : APPLICANT_HOME,
    },
    { path: APPLICANT_HOME, component: () => import('./views/ApplicantRequests.vue') },
    {
      path: '/onboarding/application/onboarding-requests/new',
      component: () => import('./views/CreateRequest.vue'),
    },
    {
      path: '/onboarding/application/onboarding-requests/:id',
      component: () => import('./views/ApplicantRequestDetail.vue'),
      props: true,
    },
    {
      path: '/onboarding/management/onboarding-requests',
      component: () => import('./views/NotaryRequests.vue'),
      beforeEnter: requireRole('NOTARY'),
    },
    {
      path: '/onboarding/management/onboarding-requests/:id',
      component: () => import('./views/NotaryRequestDetail.vue'),
      props: true,
      beforeEnter: requireRole('NOTARY'),
    },
    {
      path: '/onboarding/administration/templates',
      component: () => import('./views/Templates.vue'),
      beforeEnter: requireRole('T2IAA_M'),
    },
    {
      path: '/onboarding/administration/templates/new',
      component: () => import('./views/TemplateEdit.vue'),
      beforeEnter: requireRole('T2IAA_M'),
    },
    {
      path: '/onboarding/administration/templates/:id',
      component: () => import('./views/TemplateEdit.vue'),
      props: true,
      beforeEnter: requireRole('T2IAA_M'),
    },
    {
      path: '/onboarding/administration/templates/:id/rules',
      component: () => import('./views/Rules.vue'),
      props: true,
      beforeEnter: requireRole('T2IAA_M'),
    },
    {
      path: '/onboarding/administration/mime-types',
      component: () => import('./views/MimeTypes.vue'),
      beforeEnter: requireRole('T2IAA_M'),
    },
    { path: '/access-denied', name: 'access-denied', component: () => import('./views/AccessDenied.vue') },
    { path: '/:pathMatch(.*)*', redirect: '/' },
  ],
})
