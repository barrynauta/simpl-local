import { CredentialRef, Participant } from './models';

export interface ActionState {
  /** the action is shown */
  shown: boolean;
  /** text key of the reason when the action is shown disabled */
  reasonKey?: string;
}

export interface ParticipantActions {
  offboard: boolean;
  repeat: boolean;
  review: boolean;
  revoke: ActionState;
  suspend: ActionState;
  reactivate: ActionState;
  renew: ActionState;
}

export const REASON_OFFBOARDING = 'participants.action.disabled.offboarding';
export const REASON_OFFBOARDED = 'participants.action.disabled.offboarded';

const HIDDEN: ActionState = { shown: false };
const ENABLED: ActionState = { shown: true };

/**
 * Which actions a participant shows (P2, U8, U20, C20, m10, m13).
 * @param detail the detail page shows the four credential actions; the list shows the padlock by credential state
 * @param forcedPending a forced request waits: Review forced off-boarding replaces Off-board
 */
export function participantActions(
  participant: Pick<Participant, 'status' | 'isAuthority' | 'credential'>,
  isOperator: boolean,
  detail: boolean,
  forcedPending = false,
): ParticipantActions {
  if (!isOperator) {
    return {
      offboard: false,
      repeat: false,
      review: false,
      revoke: HIDDEN,
      suspend: HIDDEN,
      reactivate: HIDDEN,
      renew: HIDDEN,
    };
  }
  const status = participant.status;
  const canOffboard = status === 'ACTIVE' && participant.isAuthority === false;
  const review = canOffboard && forcedPending && detail;
  const lockReason =
    status === 'OFFBOARDING' ? REASON_OFFBOARDING : status === 'OFFBOARDED' ? REASON_OFFBOARDED : undefined;
  const disabled: ActionState = { shown: true, reasonKey: lockReason };
  const revoke: ActionState = status === 'OFFBOARDED' ? disabled : ENABLED;
  const lockable: ActionState = lockReason ? disabled : ENABLED;

  let suspend = lockable;
  let reactivate = lockable;
  if (!detail && !lockReason) {
    // the padlock of the list suspends or re-activates the credential in use, by its state (U20)
    const suspended = (participant.credential as CredentialRef | null | undefined)?.status === 'SUSPENDED';
    suspend = suspended ? HIDDEN : ENABLED;
    reactivate = suspended ? ENABLED : HIDDEN;
  }
  return {
    offboard: canOffboard && !review,
    repeat: status === 'OFFBOARDING',
    review,
    revoke,
    suspend,
    reactivate,
    renew: detail ? lockable : HIDDEN,
  };
}
