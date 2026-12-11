/** One validation issue of a problem response (SchemaValidationIssue). */
export interface ProblemIssue {
  code?: string;
  description?: string;
  location?: string;
}

/** A problem response (RFC 9457) as the contract defines it, with the type split into its parts. */
export interface Problem {
  type: string;
  href: string;
  title: string;
  status: number;
  detail: string;
  instance: string;
  issues: ProblemIssue[];
  /** Namespace of the URN: 'simpl' or 'iana'. */
  namespace: string;
  /** Last segment of the URN, for example 'badRequest'. */
  code: string;
  /** Last segment of the href, for example '404' or 'badRequest.html'. */
  hrefCode: string;
}

/** Problem codes by HTTP status, used when a body has no usable type. */
const CODE_BY_STATUS: Record<number, string> = {
  400: 'badRequest',
  401: 'unauthorized',
  403: 'forbidden',
  404: 'notFound',
  405: 'methodNotAllowed',
  406: 'notAcceptable',
  409: 'conflict',
  415: 'unsupportedMediaType',
  500: 'internalServerError',
};

/** Splits a problem type URN on ':' (urn:problem-type:simpl:badRequest). */
export function splitType(type: string): { namespace: string; code: string } {
  const parts = type.split(':');
  if (parts.length >= 4 && parts[0] === 'urn' && parts[1] === 'problem-type') {
    return { namespace: parts[2], code: parts.slice(3).join(':') };
  }
  return { namespace: '', code: '' };
}

/** Last path segment of the href, split on '/'. */
export function splitHref(href: string): string {
  const parts = href.split('/').filter((part) => part !== '');
  return parts.length > 0 ? parts[parts.length - 1] : '';
}

function text(value: unknown): string {
  return typeof value === 'string' ? value : '';
}

/** Reads any response body into a Problem; unknown shapes fall back on the HTTP status. */
export function parseProblem(body: unknown, status: number): Problem {
  const source = body !== null && typeof body === 'object' ? (body as Record<string, unknown>) : {};
  const type = text(source.type);
  let { namespace, code } = splitType(type);
  if (code === '') {
    namespace = 'simpl';
    code = CODE_BY_STATUS[status] ?? (status >= 500 ? 'internalServerError' : 'badRequest');
  }
  const issues = Array.isArray(source.issues)
    ? (source.issues as unknown[])
        .filter((item) => item !== null && typeof item === 'object')
        .map((item) => {
          const issue = item as Record<string, unknown>;
          return {
            code: text(issue.code),
            description: text(issue.description),
            location: text(issue.location),
          };
        })
    : [];
  const href = text(source.href);
  return {
    type: type || `urn:problem-type:${namespace}:${code}`,
    href,
    title: text(source.title),
    status: typeof source.status === 'number' ? source.status : status,
    detail: text(source.detail),
    instance: text(source.instance),
    issues,
    namespace,
    code,
    hrefCode: splitHref(href),
  };
}
