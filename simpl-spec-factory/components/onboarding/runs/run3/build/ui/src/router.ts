import { createRouter, createWebHistory, type RouteLocationGeneric, type RouteRecordRaw } from 'vue-router';
import { login, mayUseApplicantPages, isManager, isNotary, session } from './lib/auth';
import { deny, shell } from './lib/ui';

type Area = 'public' | 'applicant' | 'notary' | 'manager' | 'session';

declare module 'vue-router' {
  interface RouteMeta {
    area?: Area;
  }
}

const routes: RouteRecordRaw[] = [
  { path: '/', component: () => import('./views/PublicStart.vue'), meta: { area: 'public' as Area } },
  {
    path: '/onboarding/application/info',
    component: () => import('./views/PublicStart.vue'),
    meta: { area: 'public' as Area },
  },
  {
    path: '/onboarding/application/request',
    component: () => import('./views/LandingRedirect.vue'),
    meta: { area: 'session' as Area },
  },
  {
    path: '/onboarding/application/additional-request',
    redirect: '/onboarding/application/onboarding-requests',
  },
  {
    path: '/onboarding/application/create-onboarding-request',
    component: () => import('./views/CreateRequest.vue'),
    meta: { area: 'applicant' as Area },
  },
  {
    path: '/onboarding/application/onboarding-requests',
    component: () => import('./views/ApplicantList.vue'),
    meta: { area: 'applicant' as Area },
  },
  {
    path: '/onboarding/application/onboarding-requests/:id',
    component: () => import('./views/ApplicantDetail.vue'),
    meta: { area: 'applicant' as Area },
    props: true,
  },
  {
    path: '/application/onboarding-requests/:id',
    redirect: (to: RouteLocationGeneric) => '/onboarding/application/onboarding-requests/' + to.params.id,
  },
  {
    path: '/onboarding/onboarding-requests/:id',
    redirect: (to: RouteLocationGeneric) => '/onboarding/application/onboarding-requests/' + to.params.id,
  },
  {
    path: '/onboarding/administration',
    component: () => import('./views/NotaryList.vue'),
    meta: { area: 'notary' as Area },
  },
  {
    path: '/onboarding/administration/management/onboarding-procedures',
    component: () => import('./views/Templates.vue'),
    meta: { area: 'manager' as Area },
  },
  {
    path: '/onboarding/administration/management/onboarding-procedures/:templateId',
    component: () => import('./views/Templates.vue'),
    meta: { area: 'manager' as Area },
    props: true,
  },
  {
    path: '/onboarding/administration/:id',
    component: () => import('./views/NotaryDetail.vue'),
    meta: { area: 'notary' as Area },
    props: true,
  },
  {
    path: '/identity-provider/onboarding-requests/:id',
    redirect: (to: RouteLocationGeneric) => '/onboarding/administration/' + to.params.id,
  },
  {
    path: '/:pathMatch(.*)*',
    component: () => import('./views/NotFound.vue'),
    meta: { area: 'public' as Area },
  },
];

export const router = createRouter({ history: createWebHistory(), routes });

router.beforeEach(async (to) => {
  shell.deniedPath = '';
  const area = to.meta.area ?? 'public';
  if (area === 'public') return true;
  if (!session.authenticated) {
    await login(to.fullPath);
    return false;
  }
  const allowed =
    area === 'session' ||
    (area === 'applicant' && mayUseApplicantPages()) ||
    (area === 'notary' && isNotary()) ||
    (area === 'manager' && isManager());
  if (!allowed) deny(to.fullPath);
  return true;
});
