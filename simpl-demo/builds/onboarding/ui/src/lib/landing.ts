import { api } from './api';
import { hasNoRole, isApplicant, isManager, isNotary } from './auth';
import type { OnboardingRequest, PageOf } from './types';

/** Landing route after login (decision D67, table 0.3 of the UI digest). Null means 'Access denied'. */
export async function landingRoute(): Promise<string | null> {
  if (isNotary()) return '/onboarding/administration';
  if (isManager() && !isApplicant()) return '/onboarding/administration/management/onboarding-procedures';
  if (isApplicant()) {
    const page = await api<PageOf<OnboardingRequest>>('GET', '/v1/onboardingRequests?size=2&page=0');
    const total = page.page?.totalElements ?? page.content.length;
    if (total === 0) return '/onboarding/application/create-onboarding-request';
    if (total === 1 && page.content[0])
      return '/onboarding/application/onboarding-requests/' + page.content[0].id;
    return '/onboarding/application/onboarding-requests';
  }
  if (hasNoRole()) return '/onboarding/application/create-onboarding-request';
  return null;
}
