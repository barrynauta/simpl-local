export type RealmKind = 'applicant' | 'management';

const PUBLIC_APPLICANT_PATHS = new Set(['/onboarding/application/info', '/onboarding/application/info/']);

/** Which Keycloak realm a path needs, or null for public pages. */
export function realmForPath(path: string): RealmKind | null {
  const clean = path.split(/[?#]/u)[0] ?? '';
  if (PUBLIC_APPLICANT_PATHS.has(clean)) {
    return null;
  }
  if (clean.startsWith('/onboarding/application/')) {
    return 'applicant';
  }
  if (
    clean === '/onboarding/administration' ||
    clean.startsWith('/onboarding/administration/') ||
    clean === '/identity-provider' ||
    clean.startsWith('/identity-provider/')
  ) {
    return 'management';
  }
  return null;
}
