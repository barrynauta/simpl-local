import { config } from '../config';
import { session } from '../auth';
import { parseProblem, type Problem } from './problem';

export type ApiErrorKind = 'problem' | 'network' | 'timeout' | 'unauthorized';

/** A failed API call. */
export class ApiError extends Error {
  readonly kind: ApiErrorKind;
  readonly status: number;
  readonly problem?: Problem;

  constructor(kind: ApiErrorKind, status: number, problem?: Problem, message?: string) {
    super(message ?? problem?.detail ?? kind);
    this.name = 'ApiError';
    this.kind = kind;
    this.status = status;
    this.problem = problem;
  }
}

export interface RequestOptions {
  method?: string;
  body?: BodyInit;
  accept?: string;
  contentType?: string;
  timeoutMs?: number;
}

/**
 * Calls the API with the bearer token. Resolves with the response when it is 2xx; otherwise
 * throws an ApiError. A 401 also sends the user to the login page (D32).
 */
export async function request(path: string, options: RequestOptions = {}): Promise<Response> {
  const cfg = config();
  const headers: Record<string, string> = { Accept: options.accept ?? 'application/json' };
  if (options.contentType) {
    headers['Content-Type'] = options.contentType;
  }
  const token = await session().token();
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), options.timeoutMs ?? cfg.requestTimeoutMs);
  let response: Response;
  try {
    response = await fetch(`${cfg.apiBase}${path}`, {
      method: options.method ?? 'GET',
      headers,
      body: options.body,
      signal: controller.signal,
    });
  } catch (error) {
    if (controller.signal.aborted) {
      throw new ApiError('timeout', 0);
    }
    throw new ApiError('network', 0, undefined, error instanceof Error ? error.message : String(error));
  } finally {
    clearTimeout(timer);
  }
  if (response.ok) {
    return response;
  }
  let body: unknown = undefined;
  try {
    body = await response.json();
  } catch {
    body = undefined;
  }
  const problem = parseProblem(body, response.status);
  if (response.status === 401) {
    session().login();
    throw new ApiError('unauthorized', 401, problem);
  }
  throw new ApiError('problem', response.status, problem);
}
