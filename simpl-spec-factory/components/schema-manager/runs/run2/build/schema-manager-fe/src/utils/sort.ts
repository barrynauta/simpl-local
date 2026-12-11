export type SortDirection = 'asc' | 'desc';

export interface SortState<K extends string> {
  key: K | null;
  direction: SortDirection;
}

const NUMERIC = /^\d+$/;

function compare(a: unknown, b: unknown): number {
  const left = a ?? '';
  const right = b ?? '';
  if (typeof left === 'string' && typeof right === 'string' && NUMERIC.test(left) && NUMERIC.test(right)) {
    return Number(left) - Number(right);
  }
  return String(left).localeCompare(String(right), 'en', { sensitivity: 'base' });
}

/** D31: sorts the rows of the current page only, in the browser. */
export function sortRows<T, K extends string>(rows: readonly T[], state: SortState<K>): T[] {
  if (!state.key) {
    return [...rows];
  }
  const key = state.key;
  const factor = state.direction === 'asc' ? 1 : -1;
  return [...rows].sort(
    (a, b) => factor * compare((a as Record<string, unknown>)[key], (b as Record<string, unknown>)[key]),
  );
}

/** Next sort state after a click on a column header. */
export function toggleSort<K extends string>(state: SortState<K>, key: K): SortState<K> {
  if (state.key === key) {
    return { key, direction: state.direction === 'asc' ? 'desc' : 'asc' };
  }
  return { key, direction: 'asc' };
}

export function formatDate(value: string | null | undefined): string {
  if (!value) {
    return '';
  }
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toISOString().replace('T', ' ').slice(0, 19) + ' UTC';
}
