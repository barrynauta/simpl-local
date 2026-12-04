import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { session, login, isNotary, isManager, isApplicantLike } from './auth'
import { api, type Page, type OnboardingRequest } from './api'

const UUID = '[0-9a-fA-F-]{36}'

type Area = 'applicant' | 'notary' | 'manager' | 'any'

const routes: RouteRecordRaw[] = [
  { path: '/', component: () => import('./pages/PublicHome.vue'), meta: { public: true } },
  { path: '/onboarding/application/info', redirect: '/' },
  { path: '/landing', component: () => import('./pages/Landing.vue'), meta: { area: 'any' } },
  { path: '/access-denied', component: () => import('./pages/AccessDenied.vue'), meta: { area: 'any' } },
  // Applicant (D67, SIMPL-22676, SIMPL-31308)
  { path: '/onboarding/application/onboarding-requests', component: () => import('./pages/ApplicantList.vue'), meta: { area: 'applicant' } },
  { path: `/onboarding/application/onboarding-requests/:id(${UUID})`, component: () => import('./pages/ApplicantDetail.vue'), meta: { area: 'applicant' } },
  { path: `/application/onboarding-requests/:id(${UUID})`, redirect: (to) => `/onboarding/application/onboarding-requests/${to.params.id}` },
  { path: `/onboarding/onboarding-requests/:id(${UUID})`, redirect: (to) => `/onboarding/application/onboarding-requests/${to.params.id}` },
  { path: '/onboarding/application/create-onboarding-request', component: () => import('./pages/CreateRequest.vue'), meta: { area: 'applicant' } },
  { path: '/onboarding/application/additional-request', redirect: '/onboarding/application/onboarding-requests' },
  { path: '/onboarding/application/request', component: () => import('./pages/Landing.vue'), meta: { area: 'applicant' } },
  // Template manager (D27)
  { path: '/onboarding/administration/management/onboarding-procedures', component: () => import('./pages/Templates.vue'), meta: { area: 'manager' } },
  { path: '/onboarding/administration/management/mime-types', component: () => import('./pages/MimeTypes.vue'), meta: { area: 'manager' } },
  // Notary (SIMPL-24268, SIMPL-31016)
  { path: '/onboarding/administration', component: () => import('./pages/NotaryList.vue'), meta: { area: 'notary' } },
  { path: `/onboarding/administration/:id(${UUID})`, component: () => import('./pages/NotaryDetail.vue'), meta: { area: 'notary' } },
  { path: `/identity-provider/onboarding-requests/:id(${UUID})`, redirect: (to) => `/onboarding/administration/${to.params.id}` },
  { path: '/:rest(.*)*', component: () => import('./pages/NotFound.vue'), meta: { public: true } },
]

export const router = createRouter({ history: createWebHistory(), routes })

function allowed(area: Area): boolean {
  if (area === 'any') return true
  if (area === 'notary') return isNotary()
  if (area === 'manager') return isManager()
  return isApplicantLike() && !isNotary() && !isManager()
}

router.beforeEach(async (to) => {
  if (to.meta.public) {
    // A visitor with a session on the public page goes to the landing page (D66, D67).
    if (to.path === '/' && session.authenticated) return '/landing'
    return true
  }
  if (!session.authenticated) {
    await login(to.fullPath)
    return false
  }
  const area = (to.meta.area as Area) ?? 'any'
  if (!allowed(area)) return '/access-denied'
  return true
})

/** D67 landing: NOTARY to the request list, T2IAA_M to templates, applicant by request count. */
export async function landingRoute(): Promise<string> {
  if (isNotary()) return '/onboarding/administration'
  if (isManager()) return '/onboarding/administration/management/onboarding-procedures'
  if (!isApplicantLike()) return '/access-denied'
  if (session.roles.length === 0) return '/onboarding/application/create-onboarding-request'
  const page = await api.get<Page<OnboardingRequest>>('/v1/onboardingRequests?size=2')
  const n = page.page.totalElements
  if (n === 0) return '/onboarding/application/create-onboarding-request'
  if (n === 1) return `/onboarding/application/onboarding-requests/${page.content[0].id}`
  return '/onboarding/application/onboarding-requests'
}
