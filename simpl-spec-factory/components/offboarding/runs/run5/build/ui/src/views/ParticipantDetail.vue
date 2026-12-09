<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { t } from '../lib/texts'
import { api, effectiveState, type ForcedRequest, type Participant } from '../lib/api'
import { isOperator } from '../lib/auth'
import { formatDate, formatDateTime } from '../lib/format'
import { uiState } from '../lib/state'
import ActionButton from '../components/ActionButton.vue'
import StatusBadge from '../components/StatusBadge.vue'
import OffboardingDialog, { type DialogParticipant } from '../components/OffboardingDialog.vue'

// SC2 participant detail (SCREENS.md): status, status since, Off-board, Repeat off-boarding, the pending
// forced request and Review forced off-boarding (OFFB-27 AC3).
const route = useRoute()
const router = useRouter()
const operator = computed(() => isOperator())
const participantId = computed(() => String(route.params.participantId ?? ''))

const loading = ref(true)
const loadError = ref(false)
const participant = ref<Participant | null>(null)
const pending = ref<ForcedRequest | null>(null)
const statusHeading = ref<HTMLElement | null>(null)
const dialog = ref<{ participant: DialogParticipant; start: 'offboard' | 'repeat' | 'review'; request?: ForcedRequest | null } | null>(null)

const listLink = computed(() => ({ name: 'participants', query: route.query }))

async function goToList() {
  uiState.focusListHeading = true
  await router.push(listLink.value)
}

async function load() {
  loading.value = true
  loadError.value = false
  pending.value = null
  try {
    const answer = await api.getParticipant(participantId.value)
    if (answer.status === 404) {
      uiState.goneIds.add(participantId.value)
      await goToList()
      return
    }
    if (!answer.ok || !answer.body) throw new Error(`participant answered ${answer.status}`)
    participant.value = answer.body
    if (operator.value && answer.body.status === 'ACTIVE') {
      try {
        const requests = await api.listPendingForcedRequests(participantId.value)
        if (requests.ok && requests.body) {
          pending.value = (requests.body.items ?? []).find((r) => effectiveState(r) === 'PENDING') ?? null
        }
      } catch {
        pending.value = null
      }
    }
  } catch {
    loadError.value = true
  } finally {
    loading.value = false
  }
}

watch(participantId, () => void load(), { immediate: true })

const p = computed(() => participant.value)
const agents = computed(() => p.value?.agents ?? [])
const hasSuspended = computed(() => agents.value.some((a) => a.credentialStatus === 'SUSPENDED'))
function reasonFor(kind: 'revoke' | 'other'): string | null {
  const status = p.value?.status
  if (status === 'OFFBOARDED') return t('participants.action.disabled.offboarded')
  if (status === 'OFFBOARDING' && kind === 'other') return t('participants.action.disabled.offboarding')
  return null
}
const canOffboard = computed(() => operator.value && p.value?.status === 'ACTIVE' && p.value?.isAuthority === false && !pending.value)
const canRepeat = computed(() => operator.value && p.value?.status === 'OFFBOARDING')
const canReview = computed(() => operator.value && p.value?.status === 'ACTIVE' && !!pending.value)

async function credentialAction(status: 'REVOKED' | 'SUSPENDED' | 'VALID', labelKey: string) {
  const wanted = status === 'VALID' ? 'SUSPENDED' : status === 'SUSPENDED' ? 'VALID' : null
  const agent = agents.value.find((a) => (wanted ? a.credentialStatus === wanted : a.credentialStatus !== 'REVOKED'))
  const id = agent?.credentialId ?? p.value?.credential?.credentialId
  if (!id) return
  try {
    await api.updateCredential(id, status, t(labelKey))
  } finally {
    await load()
  }
}
async function renew() {
  if (!p.value) return
  try {
    await api.renewCredential(p.value.id, t('participants.action.renew'))
  } finally {
    await load()
  }
}

function openDialog(start: 'offboard' | 'repeat' | 'review') {
  if (!p.value) return
  dialog.value = {
    participant: { id: p.value.id, organization: p.value.organization, status: p.value.status, isAuthority: p.value.isAuthority },
    start,
    request: start === 'review' ? pending.value : null,
  }
}
async function onDialogClosed(outcome: { changed: boolean; gone: boolean }) {
  dialog.value = null
  if (outcome.gone) {
    await goToList() // U14: the participant is gone, back to the list
    return
  }
  if (outcome.changed) await load() // P6
  await nextTick()
  statusHeading.value?.focus()
}
</script>

<template>
  <section>
    <RouterLink :to="listLink" class="text-sm text-blue-800 underline focus:outline-none focus-visible:ring-2 focus-visible:ring-blue-700">
      {{ t('participants.detail.back') }}
    </RouterLink>
    <p v-if="loading && !p" role="status" class="mt-4">{{ t('participants.detail.loading') }}</p>
    <div v-else-if="loadError && !p" class="mt-4">
      <p role="alert">{{ t('participants.detail.error') }}</p>
      <button type="button" class="mt-2 rounded border border-gray-600 px-3 py-1.5 text-sm" @click="load">{{ t('participants.list.retry') }}</button>
    </div>
    <template v-else-if="p">
      <div class="mt-3 flex flex-wrap items-start justify-between gap-3">
        <h1 class="text-2xl font-bold">{{ p.organization }}</h1>
        <div v-if="operator" class="flex flex-wrap gap-2">
          <ActionButton
            v-if="canOffboard"
            variant="danger"
            :label="t('participants.action.offboard')"
            :aria-label="t('participants.action.offboard.aria', { organization: p.organization })"
            @click="openDialog('offboard')"
          />
          <ActionButton
            v-if="canRepeat"
            variant="danger"
            :label="t('participants.action.repeatOffboard')"
            :aria-label="t('participants.action.repeatOffboard.aria', { organization: p.organization })"
            @click="openDialog('repeat')"
          />
          <ActionButton
            v-if="canReview"
            variant="danger"
            :label="t('participants.action.reviewForced')"
            :aria-label="t('participants.action.reviewForced.aria', { organization: p.organization })"
            @click="openDialog('review')"
          />
          <ActionButton :label="t('participants.action.suspend')" :disabled-reason="reasonFor('other')" @click="credentialAction('SUSPENDED', 'participants.action.suspend')" />
          <ActionButton :label="t('participants.action.revoke')" :disabled-reason="reasonFor('revoke')" @click="credentialAction('REVOKED', 'participants.action.revoke')" />
        </div>
      </div>

      <dl class="mt-4 grid grid-cols-1 gap-x-6 gap-y-2 sm:grid-cols-[12rem_1fr]">
        <dt class="font-semibold">{{ t('participants.detail.field.organisation') }}</dt>
        <dd>{{ p.organization }}</dd>
        <dt class="font-semibold">{{ t('participants.detail.field.id') }}</dt>
        <dd class="font-mono text-sm">{{ p.id }}</dd>
        <dt class="font-semibold">
          <span id="status-field-heading" ref="statusHeading" tabindex="-1" class="focus:outline-none" data-status-heading>{{ t('participants.detail.field.status') }}</span>
        </dt>
        <dd data-status-field>
          <StatusBadge :status="p.status" />
          <p v-if="p.status === 'OFFBOARDING'" class="mt-1 text-sm">{{ t('participants.status.OFFBOARDING.detail') }}</p>
          <p v-else-if="p.status === 'OFFBOARDED'" class="mt-1 text-sm">{{ t('participants.status.OFFBOARDED.detail') }}</p>
          <p v-if="operator && pending" class="mt-1 text-sm font-semibold" data-forced-pending>{{ t('participants.status.forcedPending') }}</p>
        </dd>
        <dt class="font-semibold">{{ t('participants.detail.field.statusSince') }}</dt>
        <dd>{{ formatDateTime(p.statusChangeTimestamp) }}</dd>
        <dt class="font-semibold">{{ t('participants.detail.field.contactEmail') }}</dt>
        <dd>{{ p.applicantEmail ?? '' }}</dd>
        <dt class="font-semibold">{{ t('participants.detail.field.created') }}</dt>
        <dd>{{ formatDate(p.creationTimestamp) }}</dd>
      </dl>

      <section class="mt-6">
        <h2 class="text-lg font-bold">{{ t('participants.detail.credentials') }}</h2>
        <ul v-if="agents.length" class="mt-2 flex flex-col gap-1 text-sm">
          <li v-for="agent in agents" :key="agent.credentialId" class="font-mono">{{ agent.credentialId }} {{ agent.credentialStatus }} {{ agent.tier2Fqdn ?? '' }}</li>
        </ul>
        <div v-if="operator" class="mt-2 flex flex-wrap gap-2">
          <ActionButton
            v-if="hasSuspended || p.status !== 'ACTIVE'"
            :label="t('participants.action.reactivate')"
            :disabled-reason="reasonFor('other')"
            @click="credentialAction('VALID', 'participants.action.reactivate')"
          />
          <ActionButton :label="t('participants.action.renew')" :disabled-reason="reasonFor('other')" @click="renew" />
        </div>
      </section>
    </template>

    <OffboardingDialog
      v-if="dialog"
      :participant="dialog.participant"
      :start="dialog.start"
      :request="dialog.request"
      @closed="onDialogClosed"
    />
  </section>
</template>
