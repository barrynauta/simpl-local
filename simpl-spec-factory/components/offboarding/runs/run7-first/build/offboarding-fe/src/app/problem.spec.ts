import {
  ApiError,
  ProblemCode,
  errorTextKey,
  invalidStateKey,
  problemCode,
  problemInstance,
  toApiError,
} from './problem';
import { t } from './texts';

const urn = (code: string) => ({ type: `urn:problem-type:simpl:offboarding:${code}`, instance: 'urn:uuid:1' });
const err = (status: number, code: string | null): ApiError => ({ status, code: code as ProblemCode | null });

describe('problem types of the contract', () => {
  // one test per problem type of offboarding-v1.yaml: the decided text of texts.json
  const decided: [number, string, string][] = [
    [400, 'invalidInput', 'The request was not valid. Reload the page and try again.'],
    [401, 'authenticationRequired', "Your session has ended. Log in again, then check the participant's status."],
    [
      403,
      'accessDenied',
      'You are not allowed to off-board participants. Only the role that may revoke credentials may do this.',
    ],
    [
      404,
      'resourceNotFound',
      'This participant no longer exists. It is removed from the list when you close this message.',
    ],
    [406, 'notAcceptable', 'The request could not be answered in a supported format. Reload the page and try again.'],
    [
      405,
      'methodNotAllowed',
      "The off-boarding gave an unexpected answer. Check the participant's status before you try again.",
    ],
    [409, 'invalidState', 'The off-boarding is not allowed for {organization} in its current status.'],
    [
      409,
      'resourceInUse',
      "Another off-boarding of {organization} is running. It ends within about a minute; then check the participant's status.",
    ],
    [409, 'sameOperator', 'You asked for this forced off-boarding yourself. Another operator must confirm it.'],
    [413, 'payloadTooLarge', 'The request was too large. Shorten the reason and try again.'],
    [
      415,
      'unsupportedMediaType',
      'The request was sent in a format that is not supported. Reload the page and try again.',
    ],
    [500, 'internalError', 'Something went wrong before anything was changed. Try again later.'],
    [
      503,
      'dependencyUnavailable',
      "A service the off-boarding needs is not available. The status shown is the participant's current status. Try again later.",
    ],
  ];
  it.each(decided)('%i %s gives its decided text', (status, code, text) => {
    const body = urn(code);
    const apiError = toApiError(status, body);
    expect(t(errorTextKey(apiError))).toBe(text);
  });

  it('takes the last part of the URN as the type', () => {
    expect(problemCode({ type: 'urn:problem-type:simpl:offboarding:accessDenied' })).toBe('accessDenied');
    expect(problemCode({ type: 'urn:problem-type:simpl:offboarding:somethingNew' })).toBeNull();
    expect(problemCode({ type: 42 })).toBeNull();
    expect(problemCode(null)).toBeNull();
    expect(problemCode('text')).toBeNull();
  });

  it('reads the instance only when it is a text', () => {
    expect(problemInstance({ instance: 'urn:uuid:9' })).toBe('urn:uuid:9');
    expect(problemInstance({ instance: '' })).toBeUndefined();
    expect(problemInstance(undefined)).toBeUndefined();
  });

  it('shows the unexpected-answer text for a known status with an unknown type (C29)', () => {
    for (const status of [400, 401, 403, 404, 406, 409, 413, 415, 500, 503, 418]) {
      expect(errorTextKey(err(status, null))).toBe('offb.error.unknown');
    }
  });

  it('shows invalidInput and notAcceptable only for their own status and type (C29)', () => {
    expect(errorTextKey(err(400, 'accessDenied'))).toBe('offb.error.unknown');
    expect(errorTextKey(err(406, 'invalidInput'))).toBe('offb.error.unknown');
    expect(errorTextKey(err(400, 'invalidInput'))).toBe('offb.error.invalidInput');
    expect(errorTextKey(err(406, 'notAcceptable'))).toBe('offb.error.notAcceptable');
  });

  it('shows the no-answer text for a missing answer and for the 75 second limit', () => {
    expect(errorTextKey({ status: 0, code: null })).toBe('offb.error.noAnswer');
    expect(errorTextKey({ status: 0, code: null, timedOut: true })).toBe('offb.error.noAnswer');
  });

  it('chooses the invalidState text from the participant read again, never from the detail', () => {
    expect(invalidStateKey('offboard', { status: 'OFFBOARDED' })).toBe('offb.error.invalidState.offboarded');
    expect(invalidStateKey('offboard', { status: 'ACTIVE', isAuthority: true })).toBe(
      'offb.error.invalidState.authority',
    );
    expect(invalidStateKey('offboard', { status: 'ACTIVE', isAuthority: false })).toBe('offb.error.invalidState');
    expect(invalidStateKey('offboard', {})).toBe('offb.error.invalidState');
    expect(errorTextKey(err(409, 'invalidState'), 'offboard', { status: 'OFFBOARDED' })).toBe(
      'offb.error.invalidState.offboarded',
    );
  });

  it('uses the forced-request texts in D2', () => {
    expect(errorTextKey(err(409, 'invalidState'), 'forcedRequest')).toBe('offb.error.invalidState.notForceable');
    expect(errorTextKey(err(409, 'invalidState'), 'forcedReview')).toBe('offb.error.invalidState.forcedNotPending');
    expect(errorTextKey(err(409, 'resourceInUse'), 'forcedRequest')).toBe('offb.error.resourceInUse.forced');
    expect(errorTextKey(err(409, 'resourceInUse'), 'forcedReview')).toBe('offb.error.resourceInUse.forced');
    expect(errorTextKey(err(409, 'sameOperator'), 'forcedReview')).toBe('offb.error.sameOperator');
  });
});
