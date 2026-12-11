import { t } from '../i18n';
import { ApiError } from './client';
import type { Problem } from './problem';

/** A message for the user: a short summary and the lines below it. */
export interface UiMessage {
  summary: string;
  lines: string[];
}

/** The decided summary of a problem type (the contract title of that type). */
export function problemSummary(problem: Problem): string {
  const key = `problem.${problem.namespace}:${problem.code}`;
  const text = t(key);
  return text === key ? problem.title || t('problem.unknown') : text;
}

/** The detail line of a problem, with a fallback when the body has none. */
export function problemDetail(problem: Problem): string {
  if (problem.detail) {
    return problem.detail;
  }
  if (problem.code === 'forbidden') {
    return t('problem.forbiddenDetail');
  }
  return t('problem.noDetail');
}

/** Message of any failure, for notifications: summary and the detail. */
export function errorMessage(error: unknown): UiMessage {
  if (error instanceof ApiError) {
    if (error.kind === 'network') {
      return { summary: t('problem.network'), lines: [t('problem.networkDetail')] };
    }
    if (error.kind === 'timeout') {
      return { summary: t('problem.timeout'), lines: [t('problem.timeoutDetail')] };
    }
    if (error.kind === 'unauthorized') {
      return { summary: t('problem.sessionExpired'), lines: [t('problem.sessionExpiredDetail')] };
    }
    if (error.problem) {
      return { summary: problemSummary(error.problem), lines: [problemDetail(error.problem)] };
    }
  }
  return { summary: t('problem.unknown'), lines: [t('problem.noDetail')] };
}

/**
 * Message of a failed form submit (D32): the title and one line per issue description; the
 * detail when there are no issues. The create form replaces the 409 texts with the decided ones.
 */
export function formErrorMessage(error: unknown, form: 'create' | 'version'): UiMessage {
  const base = errorMessage(error);
  if (!(error instanceof ApiError) || !error.problem || error.kind !== 'problem') {
    return base;
  }
  const problem = error.problem;
  if (form === 'create' && problem.code === 'conflict') {
    const searchConflict = /published search schema/i.test(problem.detail);
    return {
      summary: base.summary,
      lines: [searchConflict ? t('create.searchConflict') : t('create.nameConflict')],
    };
  }
  const descriptions = problem.issues.map((issue) => issue.description ?? '').filter((line) => line !== '');
  if (descriptions.length > 0) {
    return { summary: base.summary, lines: [problemDetail(problem), ...descriptions] };
  }
  return base;
}
