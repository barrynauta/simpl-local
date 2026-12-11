import { Participant } from './models';
import { t } from './texts';

export interface Disabled {
  disabled: boolean;
  reason: string;
}

export function canOffboard(p: Participant, operator: boolean): boolean {
  return operator && p.status === 'ACTIVE' && p.isAuthority === false;
}

export function canRepeat(p: Participant, operator: boolean): boolean {
  return operator && p.status === 'OFFBOARDING' && p.isAuthority !== true;
}

export function credentialOf(p: Participant): { credentialId: string; status: string } | null {
  const c = p.credential ?? (p.agents && p.agents.length ? p.agents[p.agents.length - 1] : undefined);
  return c && c.credentialId ? { credentialId: c.credentialId, status: c.status ?? c.credentialStatus ?? '' } : null;
}

/** Revoke stays available while Offboarding; Suspend, Re-activate and Renew do not (U8, AD-06). */
export function revokeState(status: string): Disabled {
  return status === 'OFFBOARDED'
    ? { disabled: true, reason: t('participants.action.disabled.offboarded') }
    : { disabled: false, reason: '' };
}

export function otherState(status: string): Disabled {
  if (status === 'OFFBOARDED') {
    return { disabled: true, reason: t('participants.action.disabled.offboarded') };
  }
  if (status === 'OFFBOARDING') {
    return { disabled: true, reason: t('participants.action.disabled.offboarding') };
  }
  return { disabled: false, reason: '' };
}
