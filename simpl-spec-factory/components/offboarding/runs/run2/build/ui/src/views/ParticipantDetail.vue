<script setup lang="ts">
/** SC2 Participant detail (changed): status, status since, Off-board, Repeat, forced request waiting. */
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { t } from '../lib/texts'
import { isOperator } from '../lib/auth'
import { type ForcedRequest, type Participant, formatDateTime, getParticipant, listPendingForced } from '../lib/api'
import OffboardDialog from '../components/OffboardDialog.vue'
import CredentialActions from '../components/CredentialActions.vue'

const route = useRoute()
const router = useRouter()
const p = ref<Participant | null>(null)
const failed = ref(false)
const pending = ref<ForcedRequest | null>(null)
const dialog = ref<'offboard' | 'repeat' | 'review' | null>(null)
const statusHeading = ref<HTMLElement | null>(null)
const id = computed(() => String(route.params.participantId))
const operator = computed(() => isOperator())

async function load() {
  failed.value = false
  const a = await getParticipant(id.value)
  if (a.status === 404) {
    await router.replace({ path: '/identity-provider/participants', query: route.query })
    return
  }
  if (a.status !== 200 || !a.body) {
    failed.value = true
    return
  }
  p.value = a.body
  pending.value = null
  if (operator.value && a.body.status === 'ACTIVE') {
    const f = await listPendingForced(id.value)
    if (f.status === 200 && f.body && Array.isArray(f.body.items)) {
      pending.value = f.body.items.find((r) => r.state === 'PENDING') ?? null
    }
  }
}

watch(id, load, { immediate: true })

async function closed(removed: boolean) {
  dialog.value = null
  if (removed) {
    await router.replace({ path: '/identity-provider/participants', query: route.query })
    return
  }
  await load()
  await nextTick()
  statusHeading.value?.focus()
}
</script>

<template>
  <section>
    <RouterLink :to="{ path: '/identity-provider/participants', query: route.query }" class="text-blue-800 underline">{{ t('participants.detail.back') }}</RouterLink>
    <div v-if="failed" role="alert" class="mt-4">
      <p>{{ t('participants.status.unreadable', { organization: id }) }}</p>
      <button type="button" class="mt-2 rounded border px-3 py-1" @click="load">{{ t('participants.list.retry') }}</button>
    </div>
    <template v-else-if="p">
      <h1 class="my-4 text-2xl font-semibold">{{ p.organization }}</h1>
      <dl class="grid grid-cols-[12rem_1fr] gap-2 bg-white p-4">
        <dt class="font-medium">{{ t('participants.detail.field.organisation') }}</dt><dd>{{ p.organization }}</dd>
        <dt class="font-medium">{{ t('participants.detail.field.id') }}</dt><dd class="font-mono text-sm">{{ p.id }}</dd>
        <dt class="font-medium">{{ t('participants.detail.field.contactEmail') }}</dt><dd>{{ p.applicantEmail ?? '' }}</dd>
        <dt class="font-medium">{{ t('participants.detail.field.created') }}</dt><dd>{{ formatDateTime(p.creationTimestamp) }}</dd>
        <dt><h2 ref="statusHeading" tabindex="-1" class="font-medium">{{ t('participants.detail.field.status') }}</h2></dt>
        <dd data-testid="status">
          {{ t(`participants.status.${p.status}`) }}
          <span v-if="p.status === 'OFFBOARDING'" class="block text-sm">{{ t('participants.status.OFFBOARDING.note') }}</span>
          <span v-if="p.status !== 'ACTIVE'" class="block text-sm text-gray-600">{{ t(`participants.status.${p.status}.detail`) }}</span>
          <span v-if="pending" class="block text-sm text-orange-800" data-testid="forced-pending">{{ t('participants.status.forcedPending') }}</span>
        </dd>
        <dt class="font-medium">{{ t('participants.detail.field.statusSince') }}</dt><dd>{{ formatDateTime(p.statusChangeTimestamp) }}</dd>
      </dl>
      <div v-if="operator" class="mt-4 flex flex-wrap gap-2">
        <CredentialActions :status="p.status" uid="detail" />
        <button v-if="p.status === 'ACTIVE' && p.isAuthority === false && pending && operator" type="button"
                class="rounded bg-orange-700 px-3 py-1 text-white" data-action="review"
                :aria-label="t('participants.action.reviewForced.aria', { organization: p.organization })"
                @click="dialog = 'review'">{{ t('participants.action.reviewForced') }}</button>
        <button v-else-if="p.status === 'ACTIVE' && p.isAuthority === false" type="button" class="rounded bg-red-700 px-3 py-1 text-white"
                data-action="offboard" :aria-label="t('participants.action.offboard.aria', { organization: p.organization })"
                @click="dialog = 'offboard'">{{ t('participants.action.offboard') }}</button>
        <button v-if="p.status === 'OFFBOARDING'" type="button" class="rounded bg-red-700 px-3 py-1 text-white" data-action="repeat"
                :aria-label="t('participants.action.repeatOffboard.aria', { organization: p.organization })"
                @click="dialog = 'repeat'">{{ t('participants.action.repeatOffboard') }}</button>
      </div>
      <h2 class="mt-6 text-lg font-semibold">{{ t('participants.detail.credentials') }}</h2>
      <div v-if="operator" class="mt-2"><CredentialActions :status="p.status" :renew="true" uid="credentials" /></div>
      <OffboardDialog v-if="dialog" :participant="p" :mode="dialog" :pending="pending" @close="closed" />
    </template>
  </section>
</template>
