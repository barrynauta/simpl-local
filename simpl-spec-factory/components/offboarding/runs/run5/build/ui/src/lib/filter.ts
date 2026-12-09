export const STATUSES = ['ACTIVE', 'OFFBOARDING', 'OFFBOARDED'] as const
export type ParticipantStatus = (typeof STATUSES)[number]
export const PAGE_SIZE = 10

type QueryValue = string | null | undefined | (string | null)[]

/**
 * Reads the status filter from the page address (statuses=, repeated, U9). Values that are not a status are
 * dropped before the list is read, and dropped tells the page to show participants.filter.invalidDropped (m33).
 */
export function parseStatuses(query: QueryValue): { statuses: ParticipantStatus[]; dropped: boolean } {
  const raw = query === undefined || query === null ? [] : Array.isArray(query) ? query : [query]
  const statuses: ParticipantStatus[] = []
  let dropped = false
  for (const entry of raw) {
    if (entry === null) continue
    for (const part of entry.split(',')) {
      const value = part.trim().toUpperCase()
      if (!value) continue
      if ((STATUSES as readonly string[]).includes(value)) {
        if (!statuses.includes(value as ParticipantStatus)) statuses.push(value as ParticipantStatus)
      } else {
        dropped = true
      }
    }
  }
  return { statuses, dropped }
}

/** The page in the address is counted from 1 (U24); anything else reads as page 1. */
export function parsePage(query: QueryValue): number {
  const value = Array.isArray(query) ? query[0] : query
  if (typeof value !== 'string' || !/^\d+$/.test(value)) return 1
  const page = Number(value)
  return page >= 1 ? page : 1
}

export function buildListQuery(statuses: readonly string[], page: number): Record<string, string | string[]> {
  const query: Record<string, string | string[]> = {}
  if (statuses.length) query.statuses = [...statuses]
  if (page > 1) query.page = String(page)
  return query
}

/** listParticipants: page counted from 0 (A32), pageSize 10, statuses once per value. */
export function listParticipantsUrl(idpBase: string, statuses: readonly string[], page: number): string {
  const params = new URLSearchParams()
  params.set('page', String(Math.max(0, page - 1)))
  params.set('pageSize', String(PAGE_SIZE))
  for (const status of statuses) params.append('statuses', status)
  return `${idpBase}/participants?${params.toString()}`
}

export function pageCount(total: number): number {
  return Math.max(1, Math.ceil(total / PAGE_SIZE))
}
