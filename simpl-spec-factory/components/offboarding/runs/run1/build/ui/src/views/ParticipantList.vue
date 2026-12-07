<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Button from 'primevue/button'
import ActionButton from '../components/ActionButton.vue'
import StatusValue from '../components/StatusValue.vue'
import OffboardDialog from '../components/OffboardDialog.vue'
import CredentialDialog from '../components/CredentialDialog.vue'
import { ApiError, canOffboard, canRepeat, credentialBlock, idp, listCredential, type Participant } from '../api'
import { isOperator, login } from '../auth'
import { STATUSES, dateOnly, t } from '../texts'

/** SC1 Participant list (OFFB-18, OFFB-19, OFFB-20). The status filter lives in the page address (U9). */
const route = useRoute()
const router = useRouter()
const rows = ref<Participant[]>([])
const phase = ref<'loading' | 'loaded' | 'error'>('loading')
const dropped = ref(false)
const dialog = ref<{ p: Participant; start: 'offboard' | 'repeat' } | null>(null)
const cred = ref<{ credentialId: string; action: 'revoke' | 'suspend' | 'reactivate' } | null>(null)
const heading = ref<HTMLElement | null>(null)
const operator = computed(() => isOperator())

function fromAddress(): { valid: string[]; invalid: boolean } {
  const q = route.query.status
  const raw = (Array.isArray(q) ? q : q ? [q] : []).filter((x): x is string => typeof x === 'string')
  const valid = [...new Set(raw.filter((x) => (STATUSES as readonly string[]).includes(x)))]
  return { valid, invalid: valid.length !== raw.length }
}
const chosen = computed(() => fromAddress().valid)

async function load() {
  const { valid, invalid } = fromAddress()
  if (invalid) {
    dropped.value = true
    await router.replace({ query: { ...route.query, status: valid } })
    return
  }
  phase.value = 'loading'
  try {
    const res = await idp.list(valid)
    rows.value = res.items ?? []
    phase.value = 'loaded'
  } catch (e) {
    if (e instanceof ApiError && e.status === 401) { void login(route.fullPath); return }
    phase.value = 'error'
  }
}
watch(() => route.query.status, load, { immediate: true })

function setFilter(values: string[]) {
  dropped.value = false
  void router.replace({ query: { ...route.query, status: values } })
}
function onSelect(e: Event) {
  setFilter(Array.from((e.target as HTMLSelectElement).selectedOptions).map((o) => o.value))
}

const countText = computed(() => (rows.value.length === 1 ? t('participants.list.countOne') : t('participants.list.count', { count: rows.value.length })))

/** P6 and P8: read the list again with the same filter, then return focus. */
async function afterDialog(p: Participant, how: { notFound: boolean }) {
  dialog.value = null
  if (how.notFound) rows.value = rows.value.filter((r) => r.id !== p.id)
  await load()
  await nextTick()
  const link = document.getElementById('org-' + p.id)
  ;(how.notFound || !link ? heading.value : link)?.focus()
}
async function afterCredential() { cred.value = null; await load() }
function credAction(p: Participant): 'suspend' | 'reactivate' {
  return listCredential(p)?.status === 'SUSPENDED' ? 'reactivate' : 'suspend'
}
</script>

<template>
  <section>
    <h1 ref="heading" tabindex="-1" class="mb-4 text-2xl font-semibold outline-none">{{ t('participants.list.title') }}</h1>

    <div class="mb-4 flex flex-wrap items-start gap-3">
      <div>
        <label for="status-filter" class="block text-sm font-medium">{{ t('participants.filter.status.label') }}</label>
        <select id="status-filter" multiple size="3" :aria-label="t('participants.filter.status.aria')"
          class="mt-1 rounded border border-slate-400 bg-white p-1 text-sm" @change="onSelect">
          <option v-for="s in STATUSES" :key="s" :value="s" :selected="chosen.includes(s)">{{ t('participants.status.' + s) }}</option>
        </select>
      </div>
      <div class="flex flex-wrap items-center gap-2 pt-6 text-sm">
        <span v-if="chosen.length === 0" class="text-slate-600">{{ t('participants.filter.status.all') }}</span>
        <span v-for="s in chosen" :key="s" class="inline-flex items-center gap-1 rounded-full bg-slate-200 px-3 py-1">
          {{ t('participants.status.' + s) }}
          <button type="button" class="ml-1 font-bold" :aria-label="t('participants.filter.chip.remove.aria', { status: t('participants.status.' + s) })"
            @click="setFilter(chosen.filter((x) => x !== s))">&times;</button>
        </span>
        <Button v-if="chosen.length > 0" :label="t('participants.filter.clear')" class="rounded border border-slate-400 px-3 py-1" @click="setFilter([])" />
      </div>
    </div>
    <p v-if="dropped" role="status" class="mb-3 rounded bg-amber-100 p-2 text-sm">{{ t('participants.filter.invalidDropped') }}</p>

    <p v-if="phase === 'loading'" role="status" class="text-slate-600">{{ t('participants.list.loading') }}</p>
    <div v-else-if="phase === 'error'" role="alert" class="space-y-2">
      <p>{{ t('participants.list.error') }}</p>
      <Button :label="t('participants.list.retry')" class="rounded border border-slate-400 px-3 py-1" @click="load" />
    </div>
    <template v-else>
      <p role="status" aria-live="polite" class="mb-2 text-sm text-slate-600">{{ countText }}</p>
      <div v-if="rows.length === 0" class="space-y-2">
        <p v-if="chosen.length === 0">{{ t('participants.list.empty') }}</p>
        <template v-else>
          <p>{{ t('participants.list.emptyFiltered') }}</p>
          <Button :label="t('participants.filter.clear')" class="rounded border border-slate-400 px-3 py-1" @click="setFilter([])" />
        </template>
      </div>
      <table v-else class="w-full border-collapse bg-white text-sm">
        <thead>
          <tr class="border-b border-slate-300 text-left">
            <th scope="col" class="p-2">{{ t('participants.list.column.organisation') }}</th>
            <th scope="col" class="p-2">{{ t('participants.list.column.id') }}</th>
            <th scope="col" class="p-2">{{ t('participants.list.column.created') }}</th>
            <th scope="col" class="p-2">{{ t('participants.list.column.status') }}</th>
            <th scope="col" class="p-2">{{ t('participants.list.column.actions') }}</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="p in rows" :key="p.id" :data-participant-id="p.id" class="border-b border-slate-200 align-top">
            <td class="p-2">
              <router-link :id="'org-' + p.id" class="text-blue-800 underline"
                :to="{ path: '/identity-provider/participants/' + p.id, query: route.query }">{{ p.organization }}</router-link>
            </td>
            <td class="p-2 font-mono text-xs">{{ p.id }}</td>
            <td class="p-2">{{ dateOnly(p.creationTimestamp) }}</td>
            <td class="p-2"><StatusValue :status="p.status" /></td>
            <td class="p-2">
              <div v-if="operator" class="flex flex-wrap gap-2">
                <template v-if="listCredential(p)">
                  <ActionButton :uid="'rv-' + p.id" :label="t('participants.action.revoke')" :blocked-key="credentialBlock(p.status, 'revoke')"
                    @act="cred = { credentialId: listCredential(p)!.credentialId, action: 'revoke' }" />
                  <ActionButton :uid="'sp-' + p.id" :label="t('participants.action.' + credAction(p))" :blocked-key="credentialBlock(p.status, credAction(p))"
                    @act="cred = { credentialId: listCredential(p)!.credentialId, action: credAction(p) }" />
                </template>
                <ActionButton v-if="canOffboard(p)" :uid="'ob-' + p.id" danger :label="t('participants.action.offboard')"
                  :aria="t('participants.action.offboard.aria', { organization: p.organization })" @act="dialog = { p, start: 'offboard' }" />
                <ActionButton v-else-if="canRepeat(p)" :uid="'rp-' + p.id" danger :label="t('participants.action.repeatOffboard')"
                  :aria="t('participants.action.repeatOffboard.aria', { organization: p.organization })" @act="dialog = { p, start: 'repeat' }" />
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </template>

    <OffboardDialog v-if="dialog" :participant="dialog.p" :start="dialog.start" @closed="(how) => afterDialog(dialog!.p, how)" />
    <CredentialDialog v-if="cred" :credential-id="cred.credentialId" :action="cred.action" @done="afterCredential" />
  </section>
</template>
