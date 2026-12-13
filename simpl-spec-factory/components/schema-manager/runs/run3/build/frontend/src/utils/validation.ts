/** The schema name pattern of the API (PascalCase, 3 to 64 characters). */
export const SCHEMA_NAME_PATTERN = /^[A-Z][a-zA-Z0-9]{2,63}$/
export const MAX_TEXT_LENGTH = 4000

export function isTurtleFile(file: File | null | undefined): boolean {
  return !!file && file.name.toLowerCase().endsWith('.ttl')
}
