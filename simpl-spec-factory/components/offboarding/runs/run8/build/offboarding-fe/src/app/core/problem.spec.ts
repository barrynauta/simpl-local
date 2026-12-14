import { HttpErrorResponse } from '@angular/common/http';
import { TimeoutError } from 'rxjs';
import { classify, errorTextKey, knownCode, problemCode } from './problem';

describe('problem types', () => {
  it('takes the code after the last colon of a URN', () => {
    expect(problemCode('urn:problem-type:simpl:offboarding:invalidState')).toBe('invalidState');
  });

  it('takes the code after the last slash of a URL', () => {
    expect(problemCode('https://simpl.example/problems/resourceInUse')).toBe('resourceInUse');
  });

  it('has no code for a missing or empty type', () => {
    expect(problemCode(undefined)).toBeUndefined();
    expect(problemCode('')).toBeUndefined();
    expect(problemCode('urn:x:')).toBeUndefined();
    expect(problemCode(42)).toBeUndefined();
  });

  it('reads a problem body given as text', () => {
    const failure = classify(
      new HttpErrorResponse({
        status: 409,
        error: JSON.stringify({ type: 'urn:problem-type:simpl:offboarding:resourceInUse', instance: 'urn:uuid:1' }),
      }),
    );
    expect(failure).toEqual({ kind: 'answer', status: 409, code: 'resourceInUse', instance: 'urn:uuid:1' });
  });

  it('treats a body that is not JSON as no problem body', () => {
    const failure = classify(new HttpErrorResponse({ status: 502, error: '<html>bad gateway</html>' }));
    expect(failure).toEqual({ kind: 'answer', status: 502, code: undefined, instance: undefined });
    expect(errorTextKey(failure, 'offboard')).toBe('offb.error.unknown');
  });

  it('treats a time-out, a failed connection and anything else as no answer', () => {
    expect(classify(new TimeoutError())).toEqual({ kind: 'noAnswer' });
    expect(classify(new HttpErrorResponse({ status: 0 }))).toEqual({ kind: 'noAnswer' });
    expect(classify(new Error('x'))).toEqual({ kind: 'noAnswer' });
    expect(errorTextKey({ kind: 'noAnswer' }, 'offboard')).toBe('offb.error.noAnswer');
  });

  it('knows a type only with the status the contract gives it (C29)', () => {
    expect(knownCode({ kind: 'answer', status: 400, code: 'invalidInput' })).toBe('invalidInput');
    expect(knownCode({ kind: 'answer', status: 400, code: 'notAcceptable' })).toBeUndefined();
    expect(knownCode({ kind: 'answer', status: 406, code: 'somethingNew' })).toBeUndefined();
    expect(knownCode({ kind: 'answer', status: 405, code: 'methodNotAllowed' })).toBeUndefined();
    expect(knownCode({ kind: 'noAnswer' })).toBeUndefined();
  });

  it('chooses the invalidState text from the participant read again (U5)', () => {
    const failure = { kind: 'answer' as const, status: 409, code: 'invalidState' };
    expect(errorTextKey(failure, 'offboard', { status: 'OFFBOARDED' })).toBe('offb.error.invalidState.offboarded');
    expect(errorTextKey(failure, 'offboard', { status: 'ACTIVE', isAuthority: true })).toBe(
      'offb.error.invalidState.authority',
    );
    expect(errorTextKey(failure, 'offboard', { status: 'ACTIVE', isAuthority: false })).toBe('offb.error.invalidState');
    expect(errorTextKey(failure, 'offboard')).toBe('offb.error.invalidState');
    expect(errorTextKey(failure, 'forcedRequest')).toBe('offb.error.invalidState.notForceable');
    expect(errorTextKey(failure, 'forcedReview')).toBe('offb.error.invalidState.forcedNotPending');
  });

  it('uses the forced text for resourceInUse on a forced request', () => {
    const failure = { kind: 'answer' as const, status: 409, code: 'resourceInUse' };
    expect(errorTextKey(failure, 'offboard')).toBe('offb.error.resourceInUse');
    expect(errorTextKey(failure, 'forcedRequest')).toBe('offb.error.resourceInUse.forced');
  });
});
