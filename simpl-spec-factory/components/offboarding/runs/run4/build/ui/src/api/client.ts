import { call, OFFBOARD_TIMEOUT_MS } from './http'
import type { Credential, ForcedRequest, Offboarding, Participant, ParticipantPage } from './types'

const pid = (id: string) => encodeURIComponent(id)

export async function listParticipants(statuses: string[], page: number, pageSize = 10): Promise<ParticipantPage> {
  const { data } = await call<ParticipantPage>('idp', '/participants', {
    query: { page, pageSize, statuses: statuses.length ? statuses : undefined },
  })
  return data
}

export async function getParticipant(id: string): Promise<Participant> {
  return (await call<Participant>('idp', `/participants/${pid(id)}`)).data
}

export async function listCredentials(id: string): Promise<Credential[]> {
  const { data } = await call<{ items?: Credential[] }>('idp', `/participants/${pid(id)}/credentials`, {
    query: { page: 0, pageSize: 10 },
  })
  return data?.items ?? []
}

export async function patchCredential(credentialId: string, status: string, reason: string): Promise<void> {
  await call('idp', `/credentials/${encodeURIComponent(credentialId)}`, { method: 'PATCH', body: { status, reason } })
}

export async function renewCredential(participantId: string): Promise<void> {
  await call('idp', `/participants/${pid(participantId)}/credentials`, { method: 'POST', body: {} })
}

export async function offboardParticipant(id: string, reason: string): Promise<Offboarding> {
  return (await call<Offboarding>('api', `/participants/${pid(id)}/offboardings`, { method: 'POST', body: { reason }, timeoutMs: OFFBOARD_TIMEOUT_MS })).data
}

export async function getOffboarding(id: string, offboardingId: string): Promise<Offboarding> {
  return (await call<Offboarding>('api', `/participants/${pid(id)}/offboardings/${encodeURIComponent(offboardingId)}`)).data
}

export async function listPendingForcedRequests(id: string): Promise<ForcedRequest[]> {
  const { data } = await call<{ items?: ForcedRequest[] }>('api', `/participants/${pid(id)}/forcedOffboardingRequests`, {
    query: { states: 'PENDING' },
  })
  return data?.items ?? []
}

export async function createForcedRequest(id: string, reason: string): Promise<ForcedRequest> {
  return (await call<ForcedRequest>('api', `/participants/${pid(id)}/forcedOffboardingRequests`, { method: 'POST', body: { reason } })).data
}

export async function confirmForcedRequest(id: string, requestId: string): Promise<Offboarding> {
  return (
    await call<Offboarding>('api', `/participants/${pid(id)}/forcedOffboardingRequests/${encodeURIComponent(requestId)}/confirmation`, {
      method: 'POST',
      timeoutMs: OFFBOARD_TIMEOUT_MS,
    })
  ).data
}

export async function cancelForcedRequest(id: string, requestId: string): Promise<ForcedRequest> {
  return (await call<ForcedRequest>('api', `/participants/${pid(id)}/forcedOffboardingRequests/${encodeURIComponent(requestId)}/cancellation`, { method: 'POST' })).data
}
