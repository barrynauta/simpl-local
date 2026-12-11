function valid(iso: string | undefined | null): Date | null {
  if (!iso) return null
  const date = new Date(iso)
  return Number.isNaN(date.getTime()) ? null : date
}

/** Date only, in the user's time zone. */
export function formatDate(iso: string | undefined | null): string {
  const date = valid(iso)
  if (!date) return iso ?? ''
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

/** Date and time in the user's time zone (U16), for example 4 Dec 2026, 12:45 CET. */
export function formatDateTime(iso: string | undefined | null): string {
  const date = valid(iso)
  if (!date) return iso ?? ''
  return new Intl.DateTimeFormat('en-GB', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    timeZoneName: 'short',
  }).format(date)
}
