import { TestBed } from '@angular/core/testing';
import { RunningState, runningGuard } from './running-state';
import { credentialCall } from './credential-actions';
import { ApiService } from './api.service';
import { participant } from './testing';

describe('RunningState and its guard (U3, m32)', () => {
  it('lets the user leave when nothing runs', () => {
    const confirm = jest.spyOn(window, 'confirm');
    expect(TestBed.runInInjectionContext(() => runningGuard(null, null as any, null as any, null as any))).toBe(true);
    expect(confirm).not.toHaveBeenCalled();
  });

  it('asks with the leave warning while an off-boarding runs, and follows the answer', () => {
    const state = TestBed.inject(RunningState);
    state.set(true);
    const confirm = jest.spyOn(window, 'confirm').mockReturnValueOnce(false).mockReturnValueOnce(true);
    expect(TestBed.runInInjectionContext(() => runningGuard(null, null as any, null as any, null as any))).toBe(false);
    expect(confirm).toHaveBeenCalledWith(
      'An off-boarding is running. If you leave this page, you will not see its result. Leave anyway?',
    );
    expect(TestBed.runInInjectionContext(() => runningGuard(null, null as any, null as any, null as any))).toBe(true);
    state.set(false);
  });

  it('asks the browser to confirm a reload or close only while running', () => {
    const state = TestBed.inject(RunningState);
    const idle = new Event('beforeunload', { cancelable: true });
    window.dispatchEvent(idle);
    expect(idle.defaultPrevented).toBe(false);
    state.set(true);
    state.set(true);
    const busy = new Event('beforeunload', { cancelable: true });
    window.dispatchEvent(busy);
    expect(busy.defaultPrevented).toBe(true);
    state.set(false);
    const after = new Event('beforeunload', { cancelable: true });
    window.dispatchEvent(after);
    expect(after.defaultPrevented).toBe(false);
  });
});

describe('credential actions', () => {
  const api = {
    setCredentialStatus: jest.fn(() => 'patch'),
    renewCredential: jest.fn(() => 'renew'),
  } as unknown as ApiService;
  it('maps the actions to the Identity Provider operations', () => {
    const p = participant();
    expect(credentialCall(api, 'revoke', p)).toBe('patch');
    expect(api.setCredentialStatus).toHaveBeenLastCalledWith('zCred1', 'REVOKED', expect.any(String));
    credentialCall(api, 'suspend', p);
    expect(api.setCredentialStatus).toHaveBeenLastCalledWith('zCred1', 'SUSPENDED', expect.any(String));
    credentialCall(api, 'reactivate', p);
    expect(api.setCredentialStatus).toHaveBeenLastCalledWith('zCred1', 'VALID', expect.any(String));
    expect(credentialCall(api, 'renew', p)).toBe('renew');
  });
  it('calls nothing when the participant has no credential', () => {
    expect(credentialCall(api, 'revoke', participant({ credential: null }))).toBeNull();
  });
});
