import { PARTICIPANT_STATUSES, ParticipantStatus } from './models';

export const PAGE_SIZE = 10;

export interface ParsedFilter {
  statuses: ParticipantStatus[];
  dropped: boolean;
}

/** The statuses= parameter: comma separated, repeated, or both. Unknown values are dropped (U9, C15, m33). */
export function parseStatuses(values: string[]): ParsedFilter {
  const statuses: ParticipantStatus[] = [];
  let dropped = false;
  for (const value of values) {
    for (const part of value.split(',')) {
      const token = part.trim();
      if (token === '') {
        continue;
      }
      if ((PARTICIPANT_STATUSES as readonly string[]).includes(token)) {
        if (!statuses.includes(token as ParticipantStatus)) {
          statuses.push(token as ParticipantStatus);
        }
      } else {
        dropped = true;
      }
    }
  }
  statuses.sort((a, b) => PARTICIPANT_STATUSES.indexOf(a) - PARTICIPANT_STATUSES.indexOf(b));
  return { statuses, dropped };
}

/** The page in the address counts from 1; anything else is page 1. */
export function parsePage(value: string | null | undefined): number {
  if (value === null || value === undefined || !/^\d+$/.test(value)) {
    return 1;
  }
  const page = Number(value);
  return page >= 1 ? page : 1;
}

export function pageCount(total: number): number {
  return Math.max(1, Math.ceil(total / PAGE_SIZE));
}

export function toQueryParams(statuses: ParticipantStatus[], page: number): Record<string, string | null> {
  return {
    statuses: statuses.length > 0 ? statuses.join(',') : null,
    page: page > 1 ? String(page) : null,
  };
}

/** The query of listParticipants: statuses once per value, page counted from 0 (A32, U24). */
export function toApiParams(statuses: ParticipantStatus[], page: number): Record<string, string | string[]> {
  const params: Record<string, string | string[]> = { page: String(page - 1), pageSize: String(PAGE_SIZE) };
  if (statuses.length > 0) {
    params['statuses'] = [...statuses];
  }
  return params;
}
