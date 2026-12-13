import { describe, expect, it } from 'vitest';
import { ApiError } from '../src/api/client';
import { errorMessage, problemDetail, problemSummary } from '../src/api/messages';
import { parseProblem, splitHref, splitType } from '../src/api/problem';
import { HREF } from './helpers';

describe('problem parser', () => {
  it('splits the type URN on colons', () => {
    expect(splitType('urn:problem-type:simpl:badRequest')).toEqual({
      namespace: 'simpl',
      code: 'badRequest',
    });
    expect(splitType('urn:problem-type:iana:notFound')).toEqual({ namespace: 'iana', code: 'notFound' });
    expect(splitType('about:blank')).toEqual({ namespace: '', code: '' });
  });

  it('splits the href on slashes', () => {
    expect(splitHref(HREF.notFound)).toBe('404');
    expect(splitHref(HREF.badRequest)).toBe('badRequest.html');
    expect(splitHref('')).toBe('');
  });

  it('falls back on the HTTP status when the body is not a problem', () => {
    const parsed = parseProblem('not json', 503);
    expect(parsed.code).toBe('internalServerError');
    expect(parsed.namespace).toBe('simpl');
    expect(parsed.status).toBe(503);
    expect(parsed.type).toBe('urn:problem-type:simpl:internalServerError');
    expect(parseProblem(undefined, 418).code).toBe('badRequest');
    expect(parseProblem(null, 404).code).toBe('notFound');
  });

  it('keeps the issues and drops broken ones', () => {
    const parsed = parseProblem(
      {
        type: 'urn:problem-type:simpl:badRequest',
        issues: [{ code: 'a', description: 'b', location: 'c' }, 7, null],
      },
      400,
    );
    expect(parsed.issues).toEqual([{ code: 'a', description: 'b', location: 'c' }]);
  });
});

// One test per problem type of the contract: the decided summary (the contract title) and the detail.
const cases: [string, string, number, string, string][] = [
  ['simpl', 'badRequest', 400, 'Bad Request', 'Syntax Error: bad turtle'],
  ['simpl', 'unauthorized', 401, 'Invalid or expired token', 'Invalid or expired token'],
  ['simpl', 'forbidden', 403, 'Forbidden', 'Access to the requested resource is forbidden.'],
  ['simpl', 'notFound', 404, 'Resource Not Found', "Schema with name 'X' was not found"],
  ['iana', 'notFound', 404, 'Not Found', "Schema with name 'Y' was not found"],
  ['simpl', 'methodNotAllowed', 405, 'Method Not Allowed', 'Method PUT is not supported for this resource.'],
  [
    'simpl',
    'notAcceptable',
    406,
    'Not Acceptable',
    "'test' is not a valid event type. Valid event types are: SchemaPublished, SchemaRevoked",
  ],
  ['simpl', 'conflict', 409, 'Conflict', 'Schema is already in status REVOKED'],
  [
    'simpl',
    'unsupportedMediaType',
    415,
    'Unsupported Media Type',
    'Server refused to accept the request because the message content format is not supported.',
  ],
  ['simpl', 'internalServerError', 500, 'Internal Server Error', 'Internal Server Error'],
];

describe.each(cases)('problem type urn:problem-type:%s:%s', (namespace, code, status, summary, detail) => {
  it(`shows '${summary}' and the detail`, () => {
    const parsed = parseProblem(
      {
        type: `urn:problem-type:${namespace}:${code}`,
        href: HREF[code],
        title: 'server title',
        status,
        detail,
        instance: 'urn:uuid:1',
      },
      status,
    );
    expect(parsed.namespace).toBe(namespace);
    expect(parsed.code).toBe(code);
    expect(parsed.hrefCode).toBe(HREF[code].split('/').pop());
    expect(problemSummary(parsed)).toBe(summary);
    const kind = status === 401 ? 'unauthorized' : 'problem';
    const message = errorMessage(new ApiError(kind, status, parsed));
    if (status === 401) {
      expect(message).toEqual({
        summary: 'Session expired',
        lines: ['Your session has expired. You are sent to the login page.'],
      });
    } else {
      expect(message).toEqual({ summary, lines: [detail] });
    }
  });
});

describe('problem texts without detail', () => {
  it('uses the server title for an unknown type', () => {
    const parsed = parseProblem({ type: 'urn:problem-type:simpl:teapot', title: 'Teapot', status: 418 }, 418);
    expect(problemSummary(parsed)).toBe('Teapot');
    expect(problemDetail(parsed)).toBe('The request could not be completed.');
    const untitled = parseProblem({ type: 'urn:problem-type:simpl:teapot' }, 418);
    expect(problemSummary(untitled)).toBe('Error');
  });

  it('uses the decided 403 detail when the body has none', () => {
    expect(problemDetail(parseProblem({}, 403))).toBe('Access to the requested resource is forbidden.');
  });

  it('describes failures that are not API errors', () => {
    expect(errorMessage(new Error('boom'))).toEqual({
      summary: 'Error',
      lines: ['The request could not be completed.'],
    });
    expect(errorMessage(new ApiError('problem', 500))).toEqual({
      summary: 'Error',
      lines: ['The request could not be completed.'],
    });
  });
});
