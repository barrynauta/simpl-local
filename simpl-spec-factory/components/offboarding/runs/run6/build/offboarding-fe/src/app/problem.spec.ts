import { errorKey, isKnownProblemCode, problemCode, PROBLEM_CODES } from './problem';

describe('problemCode', () => {
  it('takes the code after the last colon of a URN', () => {
    expect(problemCode({ type: 'urn:problem-type:simpl:offboarding:invalidState' })).toBe('invalidState');
  });
  it('also accepts a URL form, split on slash', () => {
    expect(problemCode({ type: 'https://example.org/problems/resourceInUse' })).toBe('resourceInUse');
    expect(problemCode({ type: 'https://example.org/problems/resourceInUse/' })).toBe('resourceInUse');
  });
  it('returns null without a usable type', () => {
    expect(problemCode(null)).toBeNull();
    expect(problemCode('text')).toBeNull();
    expect(problemCode({})).toBeNull();
    expect(problemCode({ type: 5 })).toBeNull();
    expect(problemCode({ type: '  ' })).toBeNull();
  });
  it('returns an unknown code as written but flags it unknown', () => {
    expect(problemCode({ type: 'urn:x:somethingNew' })).toBe('somethingNew');
    expect(isKnownProblemCode('somethingNew')).toBe(false);
    expect(isKnownProblemCode(null)).toBe(false);
    expect(isKnownProblemCode('sameOperator')).toBe(true);
  });
  it('knows the 13 types of the contract', () => {
    expect(PROBLEM_CODES).toHaveLength(13);
  });
});

describe('errorKey', () => {
  const off = { operation: 'offboard' as const };
  it('uses the unexpected-answer text for unknown or missing types (C29)', () => {
    expect(errorKey(null, off)).toBe('offb.error.unknown');
    expect(errorKey('somethingNew', off)).toBe('offb.error.unknown');
    expect(errorKey('methodNotAllowed', off)).toBe('offb.error.unknown');
  });
  it('chooses the invalidState text from the re-read participant', () => {
    expect(errorKey('invalidState', { ...off, status: 'OFFBOARDED' })).toBe('offb.error.invalidState.offboarded');
    expect(errorKey('invalidState', { ...off, status: 'ACTIVE', isAuthority: true })).toBe(
      'offb.error.invalidState.authority'
    );
    expect(errorKey('invalidState', { ...off, status: 'ACTIVE', isAuthority: false })).toBe('offb.error.invalidState');
  });
  it('uses the forced texts for the forced operations', () => {
    expect(errorKey('invalidState', { operation: 'forcedCreate' })).toBe('offb.error.invalidState.notForceable');
    expect(errorKey('invalidState', { operation: 'forcedConfirm' })).toBe('offb.error.invalidState.forcedNotPending');
    expect(errorKey('invalidState', { operation: 'forcedCancel' })).toBe('offb.error.invalidState.forcedNotPending');
    expect(errorKey('resourceInUse', { operation: 'forcedCreate' })).toBe('offb.error.resourceInUse.forced');
    expect(errorKey('resourceInUse', off)).toBe('offb.error.resourceInUse');
  });
});
