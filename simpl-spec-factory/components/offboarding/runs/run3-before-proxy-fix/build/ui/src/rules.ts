import { STATUSES, type Participant, type Status, type Agent } from './types'

export function parseStatusesParam(raw: unknown): { valid: Status[]; dropped: string[] } {
  const list = Array.isArray(raw) ? raw : raw === undefined || raw === null ? [] : [raw]
  const valid: Status[] = []
  const dropped: string[] = []
  for (const item of list) {
    if (typeof item !== 'string') continue
    for (const part of item.split(',')) {
      const v = part.trim()
      if (!v) continue
      if ((STATUSES as string[]).includes(v)) {
        if (!valid.includes(v as Status)) valid.push(v as Status)
      } else dropped.push(v)
    }
  }
  return { valid, dropped }
}

export function parsePage(raw: unknown): number {
  const v = Array.isArray(raw) ? raw[0] : raw
  const n = typeof v === 'string' && /^\d+$/.test(v) ? parseInt(v, 10) : 1
  return n >= 1 ? n : 1
}

export const PAGE_SIZE = 10
export const pageCount = (total: number): number => Math.max(1, Math.ceil(total / PAGE_SIZE))

export type OffAction = 'offboard' | 'repeat' | null

/** Which off-boarding action a participant gets (OFFB-18 AC1, AC6, AC7). */
export function offboardAction(p: Participant, canOffboard: boolean): OffAction {
  if (!canOffboard) return null
  if (p.status === 'ACTIVE' && p.isAuthority === false) return 'offboard'
  if (p.status === 'OFFBOARDING') return 'repeat'
  return null
}

export type CredentialKind = 'revoke' | 'suspend' | 'reactivate' | 'renew'

/** Enabling of the existing credential actions (AD-06, U8). A reason key means disabled. */
export function credentialReasonKey(status: Status, kind: CredentialKind): string | null {
  if (status === 'OFFBOARDED') return 'participants.action.disabled.offboarded'
  if (status === 'OFFBOARDING' && kind !== 'revoke') return 'participants.action.disabled.offboarding'
  return null
}

export function pickCredential(p: Participant): Agent | undefined {
  const agents = p.agents ?? []
  return agents.find((a) => a.credentialStatus === 'VALID' || a.credentialStatus === 'SUSPENDED') ?? agents[0]
}
