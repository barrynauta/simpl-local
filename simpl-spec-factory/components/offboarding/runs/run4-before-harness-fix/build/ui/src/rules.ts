import { t } from './texts'
import type { Credential } from './api/types'

export interface ActionRule {
  show: boolean
  disabled: boolean
  reason?: string
}

export function disabledReason(status: string): string | undefined {
  if (status === 'OFFBOARDED') return t('participants.action.disabled.offboarded')
  if (status === 'OFFBOARDING') return t('participants.action.disabled.offboarding')
  return undefined
}

/**
 * Existing credential actions follow the participant status (U8, AD-06, OFFB-20 AC8, AC9).
 * Read-only users (no IATTR_M) get none (A7, m13).
 */
export function credentialRules(
  status: string,
  credential: Pick<Credential, 'status'> | undefined,
  mayAct: boolean,
  hasCredential = true,
): { revoke: ActionRule; suspend: ActionRule; reactivate: ActionRule; renew: ActionRule } {
  const none: ActionRule = { show: false, disabled: true }
  if (!mayAct) return { revoke: none, suspend: none, reactivate: none, renew: none }
  const cs = credential?.status
  if (status === 'OFFBOARDED') {
    const r = disabledReason(status)
    const d: ActionRule = { show: true, disabled: true, reason: r }
    return { revoke: d, suspend: d, reactivate: d, renew: d }
  }
  if (status === 'OFFBOARDING') {
    const r = disabledReason(status)
    const d: ActionRule = { show: true, disabled: true, reason: r }
    return {
      revoke: { show: true, disabled: !hasCredential || cs === 'REVOKED' },
      suspend: d,
      reactivate: d,
      renew: d,
    }
  }
  return {
    revoke: { show: hasCredential, disabled: cs === 'REVOKED' || cs === 'EXPIRED' },
    suspend: { show: hasCredential && cs !== 'SUSPENDED', disabled: cs === 'REVOKED' || cs === 'EXPIRED' },
    reactivate: { show: hasCredential && cs === 'SUSPENDED', disabled: false },
    renew: { show: true, disabled: false },
  }
}
