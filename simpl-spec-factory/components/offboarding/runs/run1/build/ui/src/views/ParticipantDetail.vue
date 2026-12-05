<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ActionButton from '../components/ActionButton.vue'
import StatusValue from '../components/StatusValue.vue'
import OffboardDialog from '../components/OffboardDialog.vue'
import CredentialDialog from '../components/CredentialDialog.vue'
import { ApiError, canOffboard, canRepeat, credentialBlock, idp, offb, type Credential, type ForcedRequest, type Participant } from '../api'
import { isOperator, login } from '../auth'
import { dateOnly, dateTime, t } from '../texts'

/** SC2 Participant detail (OFFB-18, OFFB-19, OFFB-20, OFFB-27). */
const props = defineProps<{ participantId: string }>()
const route = useRoute()
const router = useRouter()
const p = ref<Participant | null>(null)
const creds = ref<Credential[]>([])
const pending = ref<ForcedRequest | null>(null)
const phase = ref<'loading' | 'loaded' | 'error'>('loading')
const dialog = ref<'offboard' | 'repeat' | 'review' | null>(null)
const cred = ref<{ credentialId: string; action: 'revoke' | 'suspend' | 'reactivate' } | null>(null)
const renewFailed = ref(false)
const operator = computed(() => isOperator())
const backTo = computed(() => ({ path: '/identity-provider/participants', query: route.query }))
const first = computed(() => creds.value[0])

async function load() {
  phase.value = 'loading'
  try {
    const x = await idp.get(props.participantId)
    p.value = x
    creds.value = await idp.credentials(props.participantId).then((r) => r.items ?? []).catch(() => [])
    pending.value = null
    if (operator.value && x.status === 'ACTIVE') {
      pending.value = await offb.pending(props.participantId).then((r) => r.items?.[0] ?? null).catch(() => null)
    }
    phase.value = 'loaded'
  } catch (e) {
    if (e instanceof ApiError && e.status === 401) { void login(route.fullPath); return }
    if (e instanceof ApiError && e.status === 404) { void router.push(backTo.value); return }
    phase.value = 'error'
  }
}
watch(() => props.participantId, load, { immediate: true })

/** P6 and P8: read the participant again; focus to the status field heading, or back to SC1 after 404 (U14). */
async function afterDialog(how: { notFound: boolean }) {
  dialog.value = null
  if (how.notFound) {
    await router.push(backTo.value)
    await nextTick()
    ;(document.querySelector('h1') as HTMLElement | null)?.focus()
    return
  }
  await load()
  await nextTick()
  document.getElementById('status-heading')?.focus()
}
async function afterCredential() { cred.value = null; await load() }
function suspendOrReactivate(c?: Credential): 'suspend' | 'reactivate' { return c?.status === 'SUSPENDED' ? 'reactivate' : 'suspend' }
async function renew() {
  renewFailed.value = false
  try { await idp.renew(props.participantId); await load() } catch { renewFailed.value = true }
}
</script>

<template>
  <section>
    <router-link :to="backTo" class="text-blue-800 underline">{{ t('participants.detail.back') }}</router-link>
    <p v-if="phase === 'loading'" role="status" class="mt-4 text-slate-600">{{ t('participants.list.loading') }}</p>
    <p v-else-if="phase === 'error' || !p" role="alert" class="mt-4">{{ t('participants.status.unreadable', { organization: participantId }) }}</p>
    <template v-else>
      <h1 tabindex="-1" class="mb-4 mt-3 text-2xl font-semibold outline-none">{{ p.organization }}</h1>
      <dl class="grid grid-cols-[12rem_1fr] gap-x-4 gap-y-2 rounded bg-white p-4 text-sm">
        <dt class="font-medium">{{ t('participants.detail.field.organisation') }}</dt><dd>{{ p.organization }}</dd>
        <dt class="font-medium">{{ t('participants.detail.field.id') }}</dt><dd class="font-mono text-xs">{{ p.id }}</dd>
        <dt class="font-medium">{{ t('participants.detail.field.contactEmail') }}</dt><dd>{{ p.applicantEmail }}</dd>
        <dt class="font-medium">{{ t('participants.detail.field.created') }}</dt><dd>{{ dateOnly(p.creationTimestamp) }}</dd>
        <dt><h2 id="status-heading" tabindex="-1" class="font-medium outline-none">{{ t('participants.detail.field.status') }}</h2></dt>
        <dd>
          <StatusValue :status="p.status" />
          <p v-if="p.status === 'OFFBOARDING' || p.status === 'OFFBOARDED'" class="mt-1 text-slate-700">{{ t('participants.status.' + p.status + '.detail') }}</p>
          <p v-if="pending" class="mt-1 font-medium text-amber-800">{{ t('participants.status.forcedPending') }}</p>
        </dd>
        <dt class="font-medium">{{ t('participants.detail.field.statusSince') }}</dt><dd>{{ dateTime(p.statusChangeTimestamp) }}</dd>
      </dl>

      <div v-if="operator" class="mt-4 flex flex-wrap gap-2">
        <template v-if="first">
          <ActionButton uid="d-revoke" :label="t('participants.action.revoke')" :blocked-key="credentialBlock(p.status, 'revoke')"
            @act="cred = { credentialId: first!.credentialId, action: 'revoke' }" />
          <ActionButton uid="d-suspend" :label="t('participants.action.' + suspendOrReactivate(first))" :blocked-key="credentialBlock(p.status, suspendOrReactivate(first))"
            @act="cred = { credentialId: first!.credentialId, action: suspendOrReactivate(first) }" />
        </template>
        <ActionButton v-if="pending" uid="d-review" danger :label="t('participants.action.reviewForced')"
          :aria="t('participants.action.reviewForced.aria', { organization: p.organization })" @act="dialog = 'review'" />
        <ActionButton v-else-if="canOffboard(p)" uid="d-offboard" danger :label="t('participants.action.offboard')"
          :aria="t('participants.action.offboard.aria', { organization: p.organization })" @act="dialog = 'offboard'" />
        <ActionButton v-else-if="canRepeat(p)" uid="d-repeat" danger :label="t('participants.action.repeatOffboard')"
          :aria="t('participants.action.repeatOffboard.aria', { organization: p.organization })" @act="dialog = 'repeat'" />
      </div>

      <h2 class="mb-2 mt-6 text-lg font-semibold">{{ t('participants.detail.credentials') }}</h2>
      <ul class="space-y-2 text-sm">
        <li v-for="c in creds" :key="c.credentialId" class="flex flex-wrap items-center gap-3 rounded bg-white p-2">
          <span class="font-mono text-xs break-all">{{ c.credentialId }}</span>
          <span>{{ c.status }}</span>
          <template v-if="operator">
            <ActionButton v-if="c.status === 'SUSPENDED'" :uid="'ra-' + c.credentialId" :label="t('participants.action.reactivate')"
              :blocked-key="credentialBlock(p.status, 'reactivate')" @act="cred = { credentialId: c.credentialId, action: 'reactivate' }" />
            <ActionButton :uid="'rn-' + c.credentialId" label="Renew" :blocked-key="credentialBlock(p.status, 'renew')" @act="renew" />
          </template>
        </li>
      </ul>
      <p v-if="renewFailed" role="alert" class="mt-2 text-sm text-red-700">{{ t('offb.error.unknown') }}</p>

      <OffboardDialog v-if="dialog" :participant="p" :start="dialog" :pending="pending" @closed="afterDialog" />
      <CredentialDialog v-if="cred" :credential-id="cred.credentialId" :action="cred.action" @done="afterCredential" />
    </template>
  </section>
</template>
