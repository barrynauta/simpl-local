import { describe, expect, it } from 'vitest';
import { ApiError } from '../src/api/client';
import { formErrorMessage } from '../src/api/messages';
import { parseProblem } from '../src/api/problem';

function apiError(code: string, status: number, detail: string, issues?: unknown[]): ApiError {
  return new ApiError(
    'problem',
    status,
    parseProblem({ type: `urn:problem-type:simpl:${code}`, status, detail, issues }, status),
  );
}

describe('form error messages (D32)', () => {
  it('shows the decided text for a name conflict on create', () => {
    expect(
      formErrorMessage(apiError('conflict', 409, "Schema with name 'A' already exists"), 'create'),
    ).toEqual({
      summary: 'Conflict',
      lines: ['A schema with that name already exists.'],
    });
  });

  it('shows the decided text for the search schema conflict on create', () => {
    expect(
      formErrorMessage(
        apiError('conflict', 409, 'There exists already another published search schema.'),
        'create',
      ),
    ).toEqual({
      summary: 'Conflict',
      lines: ['There exists already a published federated search schema definition'],
    });
  });

  it('keeps the detail of a conflict on the version form', () => {
    expect(
      formErrorMessage(apiError('conflict', 409, "Schema with version '3' already exists."), 'version'),
    ).toEqual({ summary: 'Conflict', lines: ["Schema with version '3' already exists."] });
  });

  it('shows one line per issue description', () => {
    const error = apiError('badRequest', 400, 'Semantic Validation Error: two problems', [
      { code: 'semanticError', description: 'first issue', location: 'a' },
      { code: 'semanticError', description: 'second issue', location: 'b' },
      { code: 'semanticError', location: 'c' },
    ]);
    expect(formErrorMessage(error, 'create')).toEqual({
      summary: 'Bad Request',
      lines: ['Semantic Validation Error: two problems', 'first issue', 'second issue'],
    });
  });

  it('shows the detail when there are no issues', () => {
    expect(formErrorMessage(apiError('badRequest', 400, 'Invalid file extension.'), 'create')).toEqual({
      summary: 'Bad Request',
      lines: ['Invalid file extension.'],
    });
  });
});
