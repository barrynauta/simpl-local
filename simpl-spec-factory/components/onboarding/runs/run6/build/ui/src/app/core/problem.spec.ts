import { HttpErrorResponse } from '@angular/common/http';
import {
  DEFAULT_ERROR_TEXTS,
  defaultTextFor,
  fromProblem,
  localError,
  parseProblemType,
  toUiError,
  typeKeyForStatus,
} from './problem';

describe('parseProblemType', () => {
  it('splits URN types on ":" and takes the last segment', () => {
    expect(parseProblemType('urn:problem-type:simpl:notFound')).toBe('notFound');
    expect(parseProblemType('urn:problem-type:simpl:mimeTypeNotSupported')).toBe('mimeTypeNotSupported');
  });

  it('does not depend on "/" for URNs', () => {
    expect(parseProblemType('urn:problem-type:simpl/x:conflict')).toBe('conflict');
  });

  it('accepts URL style types', () => {
    expect(parseProblemType('https://example.org/problems/badRequest')).toBe('badRequest');
    expect(parseProblemType('https://example.org/problems/conflict/?a=1#x')).toBe('conflict');
  });

  it('returns null for about:blank, empty and non-strings', () => {
    expect(parseProblemType('about:blank')).toBeNull();
    expect(parseProblemType('')).toBeNull();
    expect(parseProblemType(undefined)).toBeNull();
    expect(parseProblemType(42)).toBeNull();
    expect(parseProblemType('urn:')).toBeNull();
  });

  it('handles plain names and other colon types', () => {
    expect(parseProblemType('forbidden')).toBe('forbidden');
    expect(parseProblemType('tag:simpl:gatewayTimeout')).toBe('gatewayTimeout');
  });
});

describe('typeKeyForStatus and defaultTextFor', () => {
  it('maps statuses', () => {
    expect(typeKeyForStatus(0)).toBe('network');
    expect(typeKeyForStatus(405)).toBe('methodNotAllowed');
    expect(typeKeyForStatus(406)).toBe('notAcceptable');
    expect(typeKeyForStatus(415)).toBe('unsupportedMediaType');
    expect(typeKeyForStatus(418)).toBe('badRequest');
    expect(typeKeyForStatus(599)).toBe('internalServerError');
    expect(typeKeyForStatus(302)).toBe('unknown');
  });

  it('falls back on the status and then on unknown', () => {
    expect(defaultTextFor('somethingElse', 404)).toBe(DEFAULT_ERROR_TEXTS['notFound']);
    expect(defaultTextFor('somethingElse')).toBe(DEFAULT_ERROR_TEXTS['network']);
    expect(defaultTextFor('somethingElse', 302)).toBe(DEFAULT_ERROR_TEXTS['unknown']);
  });
});

describe('fromProblem', () => {
  it('prefers detail, then title, then the default text', () => {
    expect(fromProblem(409, { type: 'urn:problem-type:simpl:conflict', title: 'T', detail: 'D' }).message).toBe('D');
    expect(fromProblem(409, { type: 'urn:problem-type:simpl:conflict', title: 'T' }).message).toBe('T');
    expect(fromProblem(409, { type: 'urn:problem-type:simpl:conflict' }).message).toBe(DEFAULT_ERROR_TEXTS['conflict']);
  });

  it('uses the status for about:blank (405, 406, 415)', () => {
    const e = fromProblem(415, { type: 'about:blank', title: '' });
    expect(e.typeKey).toBe('unsupportedMediaType');
    expect(e.message).toBe(DEFAULT_ERROR_TEXTS['unsupportedMediaType']);
  });

  it('parses JSON strings and keeps the traceId', () => {
    const e = fromProblem(500, '{"type":"urn:problem-type:simpl:internalServerError","traceId":"abc"}');
    expect(e.typeKey).toBe('internalServerError');
    expect(e.traceId).toBe('abc');
  });

  it('handles gateway bodies that are not problem+json', () => {
    expect(fromProblem(401, 'Unauthorized').message).toBe(DEFAULT_ERROR_TEXTS['unauthorized']);
    expect(fromProblem(403, '').typeKey).toBe('forbidden');
    expect(fromProblem(403, '{not json').typeKey).toBe('forbidden');
    expect(fromProblem(502, null).message).toBe(DEFAULT_ERROR_TEXTS['badGateway']);
  });
});

describe('toUiError', () => {
  it('maps timeouts, network errors and HTTP errors', () => {
    expect(toUiError({ name: 'TimeoutError' }).typeKey).toBe('timeout');
    expect(toUiError(new HttpErrorResponse({ status: 0 })).typeKey).toBe('network');
    const e = toUiError(
      new HttpErrorResponse({ status: 404, error: { type: 'urn:problem-type:simpl:notFound', detail: 'Missing' } }),
    );
    expect(e).toMatchObject({ status: 404, typeKey: 'notFound', message: 'Missing' });
  });

  it('passes UI errors through and maps anything else to unknown', () => {
    expect(toUiError({ uiError: localError('Local') }).message).toBe('Local');
    expect(toUiError(new Error('x')).typeKey).toBe('unknown');
    expect(toUiError(null).typeKey).toBe('unknown');
  });
});
