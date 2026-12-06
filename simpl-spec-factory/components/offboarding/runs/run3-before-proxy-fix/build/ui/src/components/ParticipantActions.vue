<script setup lang="ts">
import { computed } from 'vue'
import ActionButton from './ActionButton.vue'
import { t } from '../texts'
import type { Participant } from '../types'
import { credentialReasonKey, offboardAction, pickCredential, type CredentialKind } from '../rules'
import { createCredential, updateCredential } from '../api'
import { errorTextKey } from '../problem'
import { login } from '../auth'

const props = defineProps<{
  participant: Participant
  canOffboard: boolean
  variant: 'list' | 'detail'
  pendingForced?: boolean
}>()
const emit = defineEmits<{
  (e: 'offboard'): void
  (e: 'repeat'): void
  (e: 'review'): void
  (e: 'changed'): void
  (e: 'error', text: string): void
}>()

const org = computed(() => props.participant.organization)
const cred = computed(() => pickCredential(props.participant))
const credStatus = computed(() => cred.value?.credentialStatus)
const status = computed(() => props.participant.status)

const offKind = computed(() => {
  if (props.pendingForced && props.canOffboard && status.value === 'ACTIVE' && props.participant.isAuthority === false) return 'review'
  return offboardAction(props.participant, props.canOffboard)
})

const hasCred = computed(() => !!cred.value?.credentialId)
// An Active participant without a credential has nothing to revoke or suspend.
const showCredActions = computed(() => props.canOffboard && (status.value !== 'ACTIVE' || hasCred.value))
// The list has one padlock (suspend or re-activate by the credential state, U20); the detail page shows
// both when the participant is not Active, so both disabled reasons are readable.
const bothLocks = computed(() => props.variant === 'detail' && status.value !== 'ACTIVE')
const showSuspendBtn = computed(() => bothLocks.value || credStatus.value !== 'SUSPENDED')
const showReactivateBtn = computed(() => bothLocks.value || credStatus.value === 'SUSPENDED')

function reason(kind: CredentialKind): string | null {
  const k = credentialReasonKey(status.value, kind)
  return k ? t(k) : null
}

async function run(kind: CredentialKind) {
  const id = cred.value?.credentialId
  try {
    let res
    if (kind === 'renew') res = await createCredential(props.participant.id, 'Renewed by an operator')
    else {
      if (!id) return
      if (kind === 'revoke' && !window.confirm(`Revoke the credential of ${org.value}? This cannot be undone.`)) return
      const target = kind === 'revoke' ? 'REVOKED' : kind === 'suspend' ? 'SUSPENDED' : 'VALID'
      res = await updateCredential(id, target, `${kind} by an operator`)
    }
    if (res.status === 401) return await login()
    if (res.status >= 400) {
      emit('error', t(errorTextKey(res.status, res.problem?.type, 'offboard'), { organization: org.value }))
    }
  } catch {
    emit('error', t('offb.error.noAnswer'))
  }
  emit('changed')
}
</script>

<template>
  <div class="flex flex-wrap items-center gap-2" data-testid="actions" :data-participant-id="participant.id">
    <template v-if="showCredActions">
      <ActionButton testid="action-revoke" :label="t('participants.action.revoke')" :reason="reason('revoke')" @activate="run('revoke')" />
      <ActionButton v-if="showSuspendBtn" testid="action-suspend" :label="t('participants.action.suspend')" :reason="reason('suspend')" @activate="run('suspend')" />
      <ActionButton v-if="showReactivateBtn" testid="action-reactivate" :label="t('participants.action.reactivate')" :reason="reason('reactivate')" @activate="run('reactivate')" />
      <ActionButton v-if="variant === 'detail'" testid="action-renew" label="Renew" :reason="reason('renew')" @activate="run('renew')" />
    </template>
    <ActionButton
      v-if="offKind === 'offboard'"
      testid="action-offboard"
      :label="t('participants.action.offboard')"
      :aria-label="t('participants.action.offboard.aria', { organization: org })"
      @activate="emit('offboard')"
    />
    <ActionButton
      v-if="offKind === 'repeat'"
      testid="action-repeat-offboard"
      :label="t('participants.action.repeatOffboard')"
      :aria-label="t('participants.action.repeatOffboard.aria', { organization: org })"
      @activate="emit('repeat')"
    />
    <ActionButton
      v-if="offKind === 'review'"
      testid="action-review-forced"
      :label="t('participants.action.reviewForced')"
      :aria-label="t('participants.action.reviewForced.aria', { organization: org })"
      @activate="emit('review')"
    />
  </div>
</template>
