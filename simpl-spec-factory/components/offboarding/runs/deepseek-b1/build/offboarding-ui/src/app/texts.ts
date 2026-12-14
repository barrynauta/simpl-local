import raw from './texts.json';

/** All UI wording comes from specs/ux/texts.json by key (E109). */
export const texts: Record<string, string> = raw as Record<string, string>;

/** Look up a text and substitute {placeholder} values. */
export function t(key: string, params: Record<string, string | number> = {}): string {
  let value = texts[key] ?? key;
  for (const [k, v] of Object.entries(params)) {
    value = value.split('{' + k + '}').join(String(v));
  }
  return value;
}

export const statusLabels: Record<string, string> = {
  ACTIVE: t('participants.status.ACTIVE'),
  OFFBOARDING: t('participants.status.OFFBOARDING'),
  OFFBOARDED: t('participants.status.OFFBOARDED'),
};

export const outcomeLabels: Record<string, string> = {
  PASSED: t('offb.result.outcome.PASSED'),
  FAILED: t('offb.result.outcome.FAILED'),
  NOT_POSSIBLE: t('offb.result.outcome.NOT_POSSIBLE'),
  NOT_APPLICABLE: t('offb.result.outcome.NOT_APPLICABLE'),
};

export const checkLabels: Record<string, string> = {
  ACTIVE_CONTRACTS: t('offb.result.check.ACTIVE_CONTRACTS'),
  ACTIVE_RESOURCE_DESCRIPTIONS: t('offb.result.check.ACTIVE_RESOURCE_DESCRIPTIONS'),
};
