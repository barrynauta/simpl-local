<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ParticipantActions from '../components/ParticipantActions.vue'
import OffboardDialog from '../components/OffboardDialog.vue'
import { t, fmtDate } from '../texts'
import type { CloseInfo, ForcedRequest, Participant } from '../types'
import { getParticipant, listForcedOffboardingRequests } from '../api'
import { login, session } from '../auth'

const route = useRoute()
const router = useRouter()

const participant = ref<Participant | null>(null)
const pending = ref<ForcedRequest | null>(null)
const loading = ref(true)
const failed = ref(false)
const actionError = ref('')
const statusHeading = ref<HTMLElement | null>(null)
const dialog = ref<{ mode: 'confirm' | 'repeat' | 'review' } | null>(null)

const id = computed(() => String(route.params.participantId))
const canOffboard = computed(() => session.canOffboard)

async function load() {
  failed.value = false
  try {
    const res = await getParticipant(id.value)
    if (res.status === 401) return await login()
    if (res.status === 404) return void router.replace({ path: '/identity-provider/participants', query: route.query })
    if (res.status !== 200 || !res.body) throw new Error('detail')
    participant.value = res.body
    pending.value = null
    if (canOffboard.value && res.body.status === 'ACTIVE') {
      try {
        const f = await listForcedOffboardingRequests(id.value, ['PENDING'])
        if (f.status === 200) pending.value = (f.body?.items ?? []).find((r: ForcedRequest) => r.state === 'PENDING') ?? null
      } catch {
        pending.value = null
      }
    }
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
}

watch(id, load, { immediate: true })

async function onClose(info: CloseInfo) {
  dialog.value = null
  if (info.login) return await login()
  if (info.gone) return void router.push({ path: '/identity-provider/participants', query: route.query })
  if (info.reload) await load()
  await nextTick()
  statusHeading.value?.focus()
}
</script>

<template>
  <section>
    <router-link :to="{ path: '/identity-provider/participants', query: route.query }" data-testid="back-link" class="text-blue-800 underline">{{ t('participants.detail.back') }}</router-link>
    <p v-if="loading" class="mt-4">{{ t('participants.list.loading') }}</p>
    <p v-else-if="failed || !participant" role="alert" class="mt-4" data-testid="detail-error">{{ t('participants.list.error') }}</p>
    <template v-else>
      <h1 class="mt-2 text-2xl font-bold" data-testid="detail-title">{{ participant.organization }}</h1>
      <p v-if="actionError" role="alert" data-testid="action-error" class="mt-3 text-red-800">{{ actionError }}</p>
      <dl class="mt-4 grid grid-cols-[12rem_1fr] gap-y-2">
        <dt class="font-medium">{{ t('participants.detail.field.organisation') }}</dt>
        <dd data-testid="field-organisation">{{ participant.organization }}</dd>
        <dt class="font-medium">{{ t('participants.detail.field.id') }}</dt>
        <dd class="font-mono" data-testid="field-id">{{ participant.id }}</dd>
        <dt class="font-medium">{{ t('participants.detail.field.contactEmail') }}</dt>
        <dd data-testid="field-email">{{ participant.applicantEmail }}</dd>
        <dt class="font-medium">{{ t('participants.detail.field.created') }}</dt>
        <dd data-testid="field-created">{{ fmtDate(participant.creationTimestamp) }}</dd>
        <dt class="font-medium"><h2 ref="statusHeading" tabindex="-1" data-testid="status-heading">{{ t('participants.detail.field.status') }}</h2></dt>
        <dd data-testid="field-status" :data-status="participant.status">
          <span class="rounded border border-slate-500 px-2 py-0.5" data-testid="status-value">{{ t('participants.status.' + participant.status) }}</span>
          <p v-if="participant.status === 'OFFBOARDING'" class="mt-1" data-testid="status-detail">{{ t('participants.status.OFFBOARDING.detail') }}</p>
          <p v-if="participant.status === 'OFFBOARDED'" class="mt-1" data-testid="status-detail">{{ t('participants.status.OFFBOARDED.detail') }}</p>
          <p v-if="pending" class="mt-1" data-testid="forced-pending">{{ t('participants.status.forcedPending') }}</p>
        </dd>
        <dt class="font-medium">{{ t('participants.detail.field.statusSince') }}</dt>
        <dd data-testid="field-status-since">{{ fmtDate(participant.statusChangeTimestamp) }}</dd>
      </dl>

      <div class="mt-4">
        <ParticipantActions
          :participant="participant"
          :can-offboard="canOffboard"
          variant="detail"
          :pending-forced="!!pending"
          @offboard="dialog = { mode: 'confirm' }"
          @repeat="dialog = { mode: 'repeat' }"
          @review="dialog = { mode: 'review' }"
          @changed="load"
          @error="actionError = $event"
        />
      </div>

      <h2 class="mt-6 text-lg font-semibold">{{ t('participants.detail.credentials') }}</h2>
      <ul class="mt-2" data-testid="credentials">
        <li v-for="a in participant.agents ?? []" :key="a.credentialId" class="font-mono text-sm">{{ a.tier2Fqdn }} {{ a.credentialStatus }} {{ a.credentialId }}</li>
      </ul>
    </template>

    <OffboardDialog
      v-if="dialog && participant"
      :participant="participant"
      :mode="dialog.mode"
      :request="dialog.mode === 'review' ? pending : null"
      :me="session.sub"
      :me-alt="session.name"
      @close="onClose"
    />
  </section>
</template>
