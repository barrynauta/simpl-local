import { HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { GENERIC_MESSAGES, genericMessage, parseProblem, problemTypeName } from './problem';

function problemResponse(status: number, type: string, title: string, detail?: string): HttpErrorResponse {
  return new HttpErrorResponse({
    status,
    headers: new HttpHeaders({ 'content-type': 'application/problem+json' }),
    error: { type: `urn:problem-type:simpl:${type}`, title, status, detail, instance: '/v1/onboardingRequests/1', traceId: 'abc' },
  });
}

describe('parseProblem: one test per problem type', () => {
  const cases: readonly [number, string, string][] = [
    [400, 'badRequest', 'Bad Request'],
    [401, 'unauthorized', 'Unauthorized'],
    [403, 'forbidden', 'Forbidden'],
    [404, 'notFound', 'Not Found'],
    [409, 'conflict', 'Conflict'],
    [413, 'payloadTooLarge', 'Payload Too Large'],
    [415, 'unsupportedMediaType', 'Unsupported Media Type'],
    [422, 'unprocessableEntity', 'Unprocessable Entity'],
    [500, 'internalServerError', 'Internal Server Error'],
    [503, 'serviceUnavailable', 'Service Unavailable'],
    [504, 'gatewayTimeout', 'Gateway Timeout'],
  ];

  for (const [status, type, title] of cases) {
    it(`${type} (${status}) shows detail, keeps type, title, instance and traceId`, () => {
      const parsed = parseProblem(problemResponse(status, type, title, `Detail for ${type}`));
      expect(parsed.status).toBe(status);
      expect(parsed.type).toBe(type);
      expect(parsed.title).toBe(title);
      expect(parsed.instance).toBe('/v1/onboardingRequests/1');
      expect(parsed.traceId).toBe('abc');
      expect(parsed.message).toBe(`Detail for ${type}`);
    });

    it(`${type} (${status}) without detail falls back to the title`, () => {
      expect(parseProblem(problemResponse(status, type, title)).message).toBe(title);
    });
  }
});

describe('parseProblem: bodies without detail or title', () => {
  it('401 without body gives the session text', () => {
    expect(parseProblem(new HttpErrorResponse({ status: 401 })).message).toBe(GENERIC_MESSAGES.unauthorized);
  });
  it('403 without body gives the not authorised text', () => {
    expect(parseProblem(new HttpErrorResponse({ status: 403 })).message).toBe(GENERIC_MESSAGES.forbidden);
  });
  it('network error (status 0) gives the unavailable text', () => {
    const parsed = parseProblem(new HttpErrorResponse({ status: 0, error: new ProgressEvent('error') }));
    expect(parsed.status).toBe(0);
    expect(parsed.message).toBe(GENERIC_MESSAGES.unavailable);
  });
  it('503 and 504 without body give the unavailable text', () => {
    expect(parseProblem(new HttpErrorResponse({ status: 503 })).message).toBe(GENERIC_MESSAGES.unavailable);
    expect(parseProblem(new HttpErrorResponse({ status: 504 })).message).toBe(GENERIC_MESSAGES.unavailable);
  });
  it('500 with an HTML body gives the unexpected text', () => {
    const parsed = parseProblem(new HttpErrorResponse({ status: 500, error: '<html>oops</html>' }));
    expect(parsed.type).toBe('');
    expect(parsed.message).toBe(GENERIC_MESSAGES.unexpected);
  });
  it('about:blank type gives an empty type name', () => {
    const parsed = parseProblem(new HttpErrorResponse({ status: 400, error: { type: 'about:blank', title: 'Bad Request', status: 400 } }));
    expect(parsed.type).toBe('');
    expect(parsed.message).toBe('Bad Request');
  });
  it('a JSON string body is parsed', () => {
    const parsed = parseProblem(new HttpErrorResponse({ status: 409, error: JSON.stringify({ type: 'urn:x:conflict', detail: 'Taken' }) }));
    expect(parsed.type).toBe('conflict');
    expect(parsed.message).toBe('Taken');
  });
  it('blank detail is ignored', () => {
    expect(parseProblem(new HttpErrorResponse({ status: 400, error: { detail: '  ', title: 'Bad Request' } })).message).toBe('Bad Request');
  });
  it('a plain object with status is accepted', () => {
    expect(parseProblem({ status: 404, error: { detail: 'Missing' } })).toMatchObject({ status: 404, message: 'Missing' });
  });
  it('status 0 takes the status of the body', () => {
    expect(parseProblem({ status: 0, error: { status: 422, title: 'Invalid' } }).status).toBe(422);
  });
  it('a thrown Error is not an HTTP answer', () => {
    expect(parseProblem(new Error('boom'))).toEqual({ status: -1, type: '', message: GENERIC_MESSAGES.unexpected });
    expect(parseProblem(undefined).status).toBe(-1);
  });
});

describe('problemTypeName', () => {
  it('takes the last part after a colon or slash', () => {
    expect(problemTypeName('urn:problem-type:simpl:badRequest')).toBe('badRequest');
    expect(problemTypeName('https://example.org/problems/not-found')).toBe('not-found');
    expect(problemTypeName('https://example.org/problems/conflict/?x=1')).toBe('conflict');
  });
  it('gives an empty name for blank, about:blank and non-strings', () => {
    expect(problemTypeName('')).toBe('');
    expect(problemTypeName('about:blank')).toBe('');
    expect(problemTypeName(42)).toBe('');
    expect(problemTypeName(undefined)).toBe('');
  });
});

describe('genericMessage', () => {
  it('maps other statuses to the unexpected text', () => {
    expect(genericMessage(418)).toBe(GENERIC_MESSAGES.unexpected);
    expect(genericMessage(-1)).toBe(GENERIC_MESSAGES.unexpected);
  });
});
