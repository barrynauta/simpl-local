/**
 * Problem details (RFC 9457) of the Schema Manager API and the decided UI texts per problem type.
 * The problem type is parsed exactly: a URN urn:problem-type:<namespace>:<name> is split on ':'.
 */

export interface ProblemIssue {
  code?: string
  description?: string
  location?: string
}

export interface Problem {
  type?: string
  href?: string
  title?: string
  status?: number
  detail?: string
  instance?: string
  issues?: ProblemIssue[]
}

/** The problem types the API declares (decided OpenAPI, D47). */
export type ProblemKind =
  | 'badRequest'
  | 'unauthorized'
  | 'forbidden'
  | 'notFound'
  | 'ianaNotFound'
  | 'methodNotAllowed'
  | 'notAcceptable'
  | 'conflict'
  | 'payloadTooLarge'
  | 'unsupportedMediaType'
  | 'internalServerError'
  | 'serviceUnavailable'
  | 'unknown'

export interface ProblemTypeParts {
  namespace: string
  name: string
}

const URN_PREFIX = 'urn:problem-type:'
const IANA_NOT_FOUND_URL = 'https://www.iana.org/assignments/http-problem-types#not-found'

/** Splits urn:problem-type:<namespace>:<name> on ':'; any other form gives null. */
export function parseProblemType(type: string | undefined | null): ProblemTypeParts | null {
  if (!type || !type.startsWith(URN_PREFIX)) {
    return null
  }
  const parts = type.split(':')
  if (parts.length !== 4 || parts[0] !== 'urn' || parts[1] !== 'problem-type' || !parts[2] || !parts[3]) {
    return null
  }
  return { namespace: parts[2], name: parts[3] }
}

const SIMPL_KINDS: Record<string, ProblemKind> = {
  badRequest: 'badRequest',
  unauthorized: 'unauthorized',
  forbidden: 'forbidden',
  notFound: 'notFound',
  methodNotAllowed: 'methodNotAllowed',
  notAcceptable: 'notAcceptable',
  conflict: 'conflict',
  payloadTooLarge: 'payloadTooLarge',
  unsupportedMediaType: 'unsupportedMediaType',
  internalServerError: 'internalServerError',
  serviceUnavailable: 'serviceUnavailable',
}

const STATUS_KINDS: Record<number, ProblemKind> = {
  400: 'badRequest',
  401: 'unauthorized',
  403: 'forbidden',
  404: 'notFound',
  405: 'methodNotAllowed',
  406: 'notAcceptable',
  409: 'conflict',
  413: 'payloadTooLarge',
  415: 'unsupportedMediaType',
  500: 'internalServerError',
  503: 'serviceUnavailable',
}

/** The kind of a problem: from its type, else from the HTTP status. */
export function problemKind(problem: Problem, status?: number): ProblemKind {
  const parts = parseProblemType(problem.type)
  if (parts) {
    if (parts.namespace === 'iana' && parts.name === 'notFound') {
      return 'ianaNotFound'
    }
    if (parts.namespace === 'simpl' && SIMPL_KINDS[parts.name]) {
      return SIMPL_KINDS[parts.name]
    }
    return 'unknown'
  }
  if (problem.type === IANA_NOT_FOUND_URL) {
    return 'ianaNotFound'
  }
  const code = problem.status ?? status
  return (code !== undefined && STATUS_KINDS[code]) || 'unknown'
}

/** Detail of the SEARCH publication conflict (D8). */
export const SEARCH_CONFLICT_DETAIL = 'There exists already another published search schema.'

/** A message for the user: a title and one line per description (D32). */
export interface UiMessage {
  kind: ProblemKind
  title: string
  lines: string[]
}

/** Where the problem happened; some places have a fixed text (D32, D35). */
export type ProblemContext = 'createSchema' | 'newVersion' | 'list' | 'versions' | 'revoke' | 'download'

type Translate = (key: string, values?: Record<string, unknown>) => string

function issueLines(problem: Problem): string[] {
  return (problem.issues ?? [])
    .map((issue) =>
      [issue.description, issue.location ? `(${issue.location})` : ''].filter(Boolean).join(' '),
    )
    .filter((line) => line.length > 0)
}

/** The UI text of a problem, as decided per problem type and context. */
export function problemMessage(
  problem: Problem,
  context: ProblemContext,
  t: Translate,
  status?: number,
): UiMessage {
  const kind = problemKind(problem, status)
  const detail = problem.detail ? [problem.detail] : []
  if (context === 'list' && kind !== 'unauthorized') {
    return { kind, title: t('errors.listLoad'), lines: [] }
  }
  if (context === 'versions' && kind !== 'unauthorized') {
    return { kind, title: t('errors.versionsLoad'), lines: detail }
  }
  if (context === 'download' && kind !== 'unauthorized') {
    return { kind, title: t('errors.downloadTitle'), lines: detail }
  }
  switch (kind) {
    case 'badRequest':
      return {
        kind,
        title: problem.title ?? t('problems.badRequest'),
        lines: [...detail, ...issueLines(problem)],
      }
    case 'unauthorized':
      return { kind, title: t('problems.unauthorized'), lines: [] }
    case 'forbidden':
      return { kind, title: t('problems.forbidden'), lines: [] }
    case 'notFound':
      return { kind, title: t('problems.notFound'), lines: detail }
    case 'ianaNotFound':
      return { kind, title: t('problems.ianaNotFound'), lines: detail }
    case 'conflict':
      if (context === 'createSchema') {
        return {
          kind,
          title:
            problem.detail === SEARCH_CONFLICT_DETAIL ? t('errors.searchConflict') : t('errors.nameConflict'),
          lines: [],
        }
      }
      if (context === 'newVersion' && problem.detail === SEARCH_CONFLICT_DETAIL) {
        return { kind, title: t('errors.searchConflict'), lines: [] }
      }
      return { kind, title: t('problems.conflict'), lines: detail }
    case 'methodNotAllowed':
    case 'notAcceptable':
    case 'payloadTooLarge':
    case 'unsupportedMediaType':
    case 'internalServerError':
    case 'serviceUnavailable':
      return { kind, title: t(`problems.${kind}`), lines: detail }
    default:
      return { kind, title: t('problems.unknown'), lines: detail }
  }
}
