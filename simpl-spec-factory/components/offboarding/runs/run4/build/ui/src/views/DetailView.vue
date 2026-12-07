<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { t } from '../texts'
import { app, canOffboard } from '../state'
import * as api from '../api/client'
import { ApiError } from '../api/http'
import type { Credential, ForcedRequest, Participant } from '../api/types'
import StatusBadge from '../components/StatusBadge.vue'
import ActionButton from '../components/ActionButton.vue'
import OffboardFlow from '../components/OffboardFlow.vue'
import { credentialRules } from '../rules'

const route = useRoute()
const router = useRouter()
const id = computed(() => String(route.params.participantId))

const participant = ref<Participant | null>(null)
const credentials = ref<Credential[]>([])
const pending = ref<ForcedRequest | null>(null)
const state = ref<'loading' | 'loaded' | 'error'>('loading')
const dialog = ref<'confirm' | 'repeat' | 'review' | null>(null)
const statusHeading = ref<HTMLElement | null>(null)

const mayOffboard = computed(() => canOffboard())
const current = computed(() => credentials.value.find((c) => c.status === 'VALID' || c.status === 'SUSPENDED') ?? credentials.value[0])
const rules = computed(() => credentialRules(participant.value?.status ?? 'ACTIVE', current.value, mayOffboard.value, true))
const showOffboard = computed(() => mayOffboard.value && participant.value?.status === 'ACTIVE' && participant.value.isAuthority === false && !pending.value)
const showReview = computed(() => mayOffboard.value && participant.value?.status === 'ACTIVE' && !!pending.value)
const showRepeat = computed(() => mayOffboard.value && participant.value?.status === 'OFFBOARDING')

async function load() {
  state.value = 'loading'
  try {
    const p = await api.getParticipant(id.value)
    participant.value = p
    credentials.value = await api.listCredentials(id.value).catch(() => [])
    pending.value = null
    if (mayOffboard.value && p.status === 'ACTIVE') {
      const list = await api.listPendingForcedRequests(id.value).catch(() => [])
      pending.value = list.find((r) => r.state === 'PENDING') ?? null
    }
    state.value = 'loaded'
  } catch (e) {
    if (e instanceof ApiError && e.status === 404) return void router.push({ name: 'list', query: route.query })
    state.value = 'error'
  }
}
onMounted(load)

function back() {
  void router.push({ name: 'list', query: route.query })
}

async function credAction(status: 'REVOKED' | 'SUSPENDED' | 'VALID') {
  if (!current.value) return
  try {
    await api.patchCredential(current.value.credentialId, status, 'Changed by an operator on the participant page')
  } catch {
    /* the page is read again below and shows the real state */
  }
  await load()
}
async function renew() {
  try {
    await api.renewCredential(id.value)
  } catch {
    /* shown by the re-read */
  }
  await load()
}

function onClose(v: { reload: boolean; gone?: boolean; login?: boolean }) {
  dialog.value = null
  if (v.login) return app.auth?.login()
  if (v.gone) return back()
  if (!v.reload) return void nextTick(() => statusHeading.value?.focus())
  void load().then(() => nextTick(() => statusHeading.value?.focus()))
}
const fmt = (s?: string) => (s ? new Date(s).toLocaleString() : '')
</script>

<template>
  <section>
    <a href="#" data-testid="back" class="text-blue-800 underline" @click.prevent="back">{{ t('participants.detail.back') }}</a>
    <p v-if="state === 'loading'" class="mt-3" data-testid="detail-loading">{{ t('participants.list.loading') }}</p>
    <div v-else-if="state === 'error' || !participant" class="mt-3" data-testid="detail-error">
      <p>{{ t('participants.list.error') }}</p>
      <button type="button" class="rounded border border-gray-700 px-2 py-1" data-testid="detail-retry" @click="load">{{ t('participants.list.retry') }}</button>
    </div>
    <template v-else>
      <h1 class="my-3 text-2xl font-bold" data-testid="detail-title">{{ participant.organization }}</h1>
      <dl class="grid max-w-xl grid-cols-[12rem_1fr] gap-y-1 text-sm">
        <dt>{{ t('participants.detail.field.organisation') }}</dt>
        <dd data-testid="field-organisation">{{ participant.organization }}</dd>
        <dt>{{ t('participants.detail.field.id') }}</dt>
        <dd data-testid="field-id">{{ participant.id }}</dd>
        <dt>{{ t('participants.detail.field.contactEmail') }}</dt>
        <dd data-testid="field-email">{{ participant.applicantEmail }}</dd>
        <dt>{{ t('participants.detail.field.created') }}</dt>
        <dd>{{ fmt(participant.creationTimestamp) }}</dd>
        <dt ref="statusHeading" tabindex="-1" data-testid="status-heading">{{ t('participants.detail.field.status') }}</dt>
        <dd data-testid="field-status">
          <StatusBadge :status="participant.status" />
          <p v-if="participant.status === 'OFFBOARDING'" data-testid="status-detail">{{ t('participants.status.OFFBOARDING.detail') }}</p>
          <p v-if="participant.status === 'OFFBOARDED'" data-testid="status-detail">{{ t('participants.status.OFFBOARDED.detail') }}</p>
          <p v-if="pending" data-testid="forced-pending">{{ t('participants.status.forcedPending') }}</p>
        </dd>
        <dt>{{ t('participants.detail.field.statusSince') }}</dt>
        <dd data-testid="field-status-since">{{ fmt(participant.statusChangeTimestamp) }}</dd>
      </dl>

      <div class="my-4 flex flex-wrap gap-2" data-testid="action-bar">
        <ActionButton v-if="rules.revoke.show" :label="t('participants.action.revoke')" testid="action-revoke" :reason="rules.revoke.reason" :disabled="rules.revoke.disabled" @activate="credAction('REVOKED')" />
        <ActionButton v-if="rules.suspend.show" :label="t('participants.action.suspend')" testid="action-suspend" :reason="rules.suspend.reason" :disabled="rules.suspend.disabled" @activate="credAction('SUSPENDED')" />
        <ActionButton v-if="rules.reactivate.show" :label="t('participants.action.reactivate')" testid="action-reactivate" :reason="rules.reactivate.reason" :disabled="rules.reactivate.disabled" @activate="credAction('VALID')" />
        <ActionButton v-if="rules.renew.show" label="Renew" testid="action-renew" :reason="rules.renew.reason" :disabled="rules.renew.disabled" @activate="renew" />
        <ActionButton v-if="showOffboard" :label="t('participants.action.offboard')" :aria-label="t('participants.action.offboard.aria', { organization: participant.organization })" testid="action-offboard" danger @activate="dialog = 'confirm'" />
        <ActionButton v-if="showRepeat" :label="t('participants.action.repeatOffboard')" :aria-label="t('participants.action.repeatOffboard.aria', { organization: participant.organization })" testid="action-repeat" @activate="dialog = 'repeat'" />
        <ActionButton v-if="showReview" :label="t('participants.action.reviewForced')" :aria-label="t('participants.action.reviewForced.aria', { organization: participant.organization })" testid="action-review-forced" @activate="dialog = 'review'" />
      </div>

      <h2 class="mt-4 text-lg font-semibold" data-testid="credentials-heading">{{ t('participants.detail.credentials') }}</h2>
      <ul class="text-sm" data-testid="credential-list">
        <li v-for="c in credentials" :key="c.credentialId" :data-testid="`credential-${c.credentialId}`">{{ c.credentialId }}: {{ c.status }}<span v-if="c.expiryDate"> ({{ fmt(c.expiryDate) }})</span></li>
      </ul>

      <OffboardFlow v-if="dialog" :participant="participant" :mode="dialog" :request="dialog === 'review' ? (pending ?? undefined) : undefined" @close="onClose" />
    </template>
  </section>
</template>
