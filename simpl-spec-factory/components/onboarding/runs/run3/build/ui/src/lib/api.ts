import { accessToken } from './auth';
import { config } from './config';

export interface Problem {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  instance?: string;
}

export class ApiError extends Error {
  status: number;
  problem: Problem;
  constructor(status: number, problem: Problem) {
    super(problem.detail || problem.title || 'Request failed with status ' + status);
    this.status = status;
    this.problem = problem;
  }
}

export async function api<T>(method: string, path: string, body?: unknown): Promise<T> {
  const headers: Record<string, string> = { Accept: 'application/json' };
  const token = await accessToken();
  if (token) headers.Authorization = 'Bearer ' + token;
  let payload: string | undefined;
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
    payload = JSON.stringify(body);
  }
  let res: Response;
  try {
    res = await fetch(config.apiBaseUrl + path, { method, headers, body: payload });
  } catch {
    throw new ApiError(0, {
      title: 'Network error',
      detail: 'The service could not be reached. Please try again.',
    });
  }
  const text = await res.text();
  let data: unknown = undefined;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = undefined;
    }
  }
  if (!res.ok) {
    const p = (data && typeof data === 'object' ? data : {}) as Problem;
    throw new ApiError(res.status, { status: res.status, ...p });
  }
  return data as T;
}

export function errorText(e: unknown): string {
  if (e instanceof ApiError) return e.problem.detail || e.problem.title || e.message;
  if (e instanceof Error) return e.message;
  return 'An unexpected error occurred';
}

export function qs(params: Record<string, string | number | undefined | null>): string {
  const u = new URLSearchParams();
  for (const [k, v] of Object.entries(params)) {
    if (v !== undefined && v !== null && v !== '') u.append(k, String(v));
  }
  const s = u.toString();
  return s ? '?' + s : '';
}
