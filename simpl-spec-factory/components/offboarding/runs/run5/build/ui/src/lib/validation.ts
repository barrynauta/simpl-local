export const REASON_MIN = 20
export const REASON_MAX = 2000

/** A reason is required: 20 to 2000 characters, not only spaces (m28, OFFB-18 AC9, OFFB-27 AC2). */
export function isValidReason(value: string | null | undefined): boolean {
  if (typeof value !== 'string') return false
  return value.length <= REASON_MAX && value.trim().length >= REASON_MIN
}
