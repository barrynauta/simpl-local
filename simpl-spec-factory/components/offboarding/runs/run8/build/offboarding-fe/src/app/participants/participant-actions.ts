import { CredentialStatus, Participant } from '../core/models';

export type CredentialAction = 'revoke' | 'suspend' | 'reactivate' | 'renew';

export interface ActionView {
  action: CredentialAction;
  labelKey: string;
  reasonKey: string;
  target: CredentialStatus | null;
}

const LABEL: Record<CredentialAction, string> = {
  revoke: 'participants.action.revoke',
  suspend: 'participants.action.suspend',
  reactivate: 'participants.action.reactivate',
  renew: 'participants.action.renew',
};

const TARGET: Record<CredentialAction, CredentialStatus | null> = {
  revoke: 'REVOKED',
  suspend: 'SUSPENDED',
  reactivate: 'VALID',
  renew: null,
};

/**
 * The existing credential actions follow the status (P2, U8, U20, AD-06): Offboarding keeps Revoke and disables
 * Suspend, Re-activate and Renew; Offboarded disables all. For an Active participant the padlock shows Suspend or
 * Re-activate by the state of the credential in use, as today.
 */
export function credentialActions(participant: Participant, actions: CredentialAction[]): ActionView[] {
  const status = participant.status;
  const credential = participant.credential?.status;
  return actions
    .filter((action) => {
      if (status !== 'ACTIVE') {
        return true;
      }
      if (action === 'suspend') {
        return credential !== 'SUSPENDED';
      }
      if (action === 'reactivate') {
        return credential === 'SUSPENDED';
      }
      return true;
    })
    .map((action) => {
      let reasonKey = '';
      if (status === 'OFFBOARDED') {
        reasonKey = 'participants.action.disabled.offboarded';
      } else if (status === 'OFFBOARDING' && action !== 'revoke') {
        reasonKey = 'participants.action.disabled.offboarding';
      }
      return { action, labelKey: LABEL[action], reasonKey, target: TARGET[action] };
    });
}

/** Off-board only for IATTR_M, status ACTIVE and isAuthority present and false (C20, m10). */
export function canOffboard(participant: Participant, canManage: boolean): boolean {
  return canManage && participant.status === 'ACTIVE' && participant.isAuthority === false;
}

/** Repeat off-boarding only for IATTR_M and status OFFBOARDING (OFFB-18 AC7). */
export function canRepeat(participant: Participant, canManage: boolean): boolean {
  return canManage && participant.status === 'OFFBOARDING';
}
