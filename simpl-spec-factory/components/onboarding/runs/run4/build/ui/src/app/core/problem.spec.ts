import { HttpErrorResponse } from '@angular/common/http';
import { PROBLEM_TEXTS, ProblemName, RequestTimeoutError, parseProblemBody, problemTypeSegment, toProblem } from './problem';

const CASES: { name: ProblemName; status: number }[] = [
  { name: 'badRequest', status: 400 },
  { name: 'unauthorized', status: 401 },
  { name: 'forbidden', status: 403 },
  { name: 'notFound', status: 404 },
  { name: 'conflict', status: 409 },
  { name: 'payloadTooLarge', status: 413 },
  { name: 'unsupportedMediaType', status: 415 },
  { name: 'unprocessableEntity', status: 422 },
  { name: 'internalServerError', status: 500 },
  { name: 'serviceUnavailable', status: 503 },
  { name: 'gatewayTimeout', status: 504 },
];

function httpError(status: number, body: unknown): HttpErrorResponse {
  return new HttpErrorResponse({ status, error: body, url: 'http://localhost:8396/onboardingApplicantApi/v1/x' });
}

describe('problem parsing', () => {
  for (const c of CASES) {
    it(`${c.name} (${c.status}) without detail shows its decided text`, () => {
      const p = toProblem(httpError(c.status, { type: `urn:problem-type:simpl:${c.name}`, title: 'T', status: c.status }));
      expect(p.name).toBe(c.name);
      expect(p.message).toBe(PROBLEM_TEXTS[c.name]);
    });
  }

  it('405 from Spring (type about:blank) shows the methodNotAllowed text', () => {
    const p = toProblem(httpError(405, { type: 'about:blank', title: 'Method Not Allowed', status: 405 }));
    expect(p.name).toBe('methodNotAllowed');
    expect(p.message).toBe(PROBLEM_TEXTS.methodNotAllowed);
  });

  it('406 from Spring (type about:blank) shows the notAcceptable text', () => {
    const p = toProblem(httpError(406, { type: 'about:blank', status: 406 }));
    expect(p.name).toBe('notAcceptable');
    expect(p.message).toBe(PROBLEM_TEXTS.notAcceptable);
  });

  it('shows detail when present (story messages)', () => {
    const p = toProblem(
      httpError(400, { type: 'urn:problem-type:simpl:badRequest', title: 'Bad Request', status: 400, detail: 'Missing mandatory documents' }),
    );
    expect(p.message).toBe('Missing mandatory documents');
  });

  it('keeps traceId', () => {
    const p = toProblem(httpError(409, { type: 'urn:problem-type:simpl:conflict', detail: 'Operation not permitted', traceId: 'abc' }));
    expect(p.traceId).toBe('abc');
    expect(p.message).toBe('Operation not permitted');
  });

  it('URN form: last segment after the colon', () => {
    expect(problemTypeSegment('urn:problem-type:simpl:unprocessableEntity')).toBe('unprocessableEntity');
    const p = parseProblemBody(422, { type: 'urn:problem-type:simpl:unprocessableEntity' });
    expect(p.name).toBe('unprocessableEntity');
  });

  it('URL form: last segment after the slash', () => {
    expect(problemTypeSegment('https://simpl.example/problems/notFound')).toBe('notFound');
    expect(problemTypeSegment('https://simpl.example/problems/conflict/')).toBe('conflict');
    const p = parseProblemBody(404, { type: 'https://simpl.example/problems/notFound', detail: undefined });
    expect(p.name).toBe('notFound');
    expect(p.message).toBe(PROBLEM_TEXTS.notFound);
  });

  it('type names a different problem than the status: the type wins', () => {
    const p = parseProblemBody(400, { type: 'urn:problem-type:simpl:conflict' });
    expect(p.name).toBe('conflict');
  });

  it('unknown type segment falls back to the status', () => {
    const p = parseProblemBody(409, { type: 'urn:problem-type:simpl:invalidState' });
    expect(p.name).toBe('conflict');
    expect(p.message).toBe(PROBLEM_TEXTS.conflict);
  });

  it('missing body falls back to the status text', () => {
    expect(toProblem(httpError(503, null)).message).toBe(PROBLEM_TEXTS.serviceUnavailable);
    expect(toProblem(httpError(500, '')).message).toBe(PROBLEM_TEXTS.internalServerError);
  });

  it('body as a JSON string is parsed', () => {
    const p = toProblem(httpError(400, JSON.stringify({ type: 'urn:problem-type:simpl:badRequest', detail: 'eIDAS Login feature disabled' })));
    expect(p.message).toBe('eIDAS Login feature disabled');
  });

  it('network failure (status 0) shows the service unavailable text', () => {
    const p = toProblem(new HttpErrorResponse({ status: 0, error: new ProgressEvent('error') }));
    expect(p.name).toBe('networkError');
    expect(p.message).toBe('The service is currently unavailable. Please try again later.');
  });

  it('time limit shows the timeout text', () => {
    expect(toProblem(new RequestTimeoutError()).message).toBe(PROBLEM_TEXTS.timeout);
  });

  it('anything else never gives an empty message', () => {
    expect(toProblem(new Error('x')).message).toBe(PROBLEM_TEXTS.unknown);
    expect(toProblem(undefined).message).toBe(PROBLEM_TEXTS.unknown);
  });
});
