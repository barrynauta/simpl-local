import { participantActions } from './actions';

const credential = (status: 'VALID' | 'SUSPENDED') => ({ credentialId: 'c', status });

describe('participant actions', () => {
  it('offers Off-board for an active participant that is not the authority, to IATTR_M only (OFFB-18 AC1, AC6)', () => {
    expect(participantActions({ status: 'ACTIVE', isAuthority: false }, true, false).offboard).toBe(true);
    expect(participantActions({ status: 'ACTIVE', isAuthority: false }, false, false).offboard).toBe(false);
    expect(participantActions({ status: 'ACTIVE', isAuthority: true }, true, false).offboard).toBe(false);
    expect(participantActions({ status: 'ACTIVE' }, true, false).offboard).toBe(false);
    expect(participantActions({ status: 'OFFBOARDED', isAuthority: false }, true, false).offboard).toBe(false);
  });
  it('offers Repeat off-boarding instead of Off-board for OFFBOARDING, to IATTR_M only (OFFB-18 AC7)', () => {
    const a = participantActions({ status: 'OFFBOARDING', isAuthority: false }, true, false);
    expect(a.repeat).toBe(true);
    expect(a.offboard).toBe(false);
    expect(participantActions({ status: 'OFFBOARDING', isAuthority: false }, false, false).repeat).toBe(false);
  });
  it('shows no action at all to a read-only user (m13)', () => {
    const a = participantActions({ status: 'ACTIVE', isAuthority: false }, false, true);
    expect([
      a.offboard,
      a.repeat,
      a.review,
      a.revoke.shown,
      a.suspend.shown,
      a.reactivate.shown,
      a.renew.shown,
    ]).toEqual(Array(7).fill(false));
  });
  it('keeps Revoke available and disables the rest with the Offboarding reason (OFFB-20 AC8)', () => {
    const a = participantActions({ status: 'OFFBOARDING', isAuthority: false }, true, true);
    expect(a.revoke).toEqual({ shown: true });
    for (const x of [a.suspend, a.reactivate, a.renew]) {
      expect(x).toEqual({ shown: true, reasonKey: 'participants.action.disabled.offboarding' });
    }
  });
  it('disables all four with the Offboarded reason (OFFB-20 AC9)', () => {
    const a = participantActions({ status: 'OFFBOARDED', isAuthority: false }, true, true);
    for (const x of [a.revoke, a.suspend, a.reactivate, a.renew]) {
      expect(x).toEqual({ shown: true, reasonKey: 'participants.action.disabled.offboarded' });
    }
  });
  it('shows the padlock of the list by the credential state, both disabled when the participant is not active (U20)', () => {
    const valid = participantActions(
      { status: 'ACTIVE', isAuthority: false, credential: credential('VALID') },
      true,
      false,
    );
    expect([valid.suspend.shown, valid.reactivate.shown, valid.renew.shown]).toEqual([true, false, false]);
    const suspended = participantActions(
      { status: 'ACTIVE', isAuthority: false, credential: credential('SUSPENDED') },
      true,
      false,
    );
    expect([suspended.suspend.shown, suspended.reactivate.shown]).toEqual([false, true]);
    const locked = participantActions(
      { status: 'OFFBOARDING', isAuthority: false, credential: credential('SUSPENDED') },
      true,
      false,
    );
    expect([locked.suspend.shown, locked.reactivate.shown]).toEqual([true, true]);
    expect(locked.suspend.reasonKey).toBe('participants.action.disabled.offboarding');
  });
  it('replaces Off-board with Review forced off-boarding on the detail page when a request is pending (OFFB-27 AC3)', () => {
    const a = participantActions({ status: 'ACTIVE', isAuthority: false }, true, true, true);
    expect([a.offboard, a.review]).toEqual([false, true]);
    const list = participantActions({ status: 'ACTIVE', isAuthority: false }, true, false, true);
    expect([list.offboard, list.review]).toEqual([true, false]);
  });
});
