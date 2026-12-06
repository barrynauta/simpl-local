<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { t } from '../texts'
import { app, canOffboard } from '../state'
import { STATUSES, parsePage, parseStatuses } from '../filter'
import * as api from '../api/client'
import type { Credential, Participant } from '../api/types'
import StatusBadge from '../components/StatusBadge.vue'
import ActionButton from '../components/ActionButton.vue'
import OffboardFlow from '../components/OffboardFlow.vue'
import { disabledReason, credentialRules } from '../rules'

const PAGE_SIZE = 10
const route = useRoute()
const router = useRouter()

const rows = ref<Participant[]>([])
const total = ref(0)
const state = ref<'loading' | 'loaded' | 'error'>('loading')
const filterOpen = ref(false)
const headingEl = ref<HTMLElement | null>(null)
const dialog = ref<{ participant: Participant; mode: 'confirm' | 'repeat' } | null>(null)

const parsed = computed(() => parseStatuses(route.query.statuses as never))
const statuses = computed(() => parsed.value.valid)
const page = computed(() => parsePage(route.query.page as never))
const pageCount = computed(() => Math.max(1, Math.ceil(total.value / PAGE_SIZE)))
const mayOffboard = computed(() => canOffboard())

async function load() {
  state.value = 'loading'
  try {
    const res = await api.listParticipants(statuses.value, page.value - 1, PAGE_SIZE)
    rows.value = res.items ?? []
    total.value = res.total ?? rows.value.length
    state.value = 'loaded'
  } catch {
    state.value = 'error'
  }
}

watch(() => route.fullPath, () => {
  if (route.name === 'list') void load()
})
onMounted(load)

function setFilter(next: string[]) {
  void router.push({ name: 'list', query: next.length ? { statuses: next.join(',') } : {} })
}
function toggle(s: string) {
  setFilter(statuses.value.includes(s) ? statuses.value.filter((x) => x !== s) : [...statuses.value, s])
}
function goPage(p: number) {
  void router.push({ name: 'list', query: { ...(statuses.value.length ? { statuses: statuses.value.join(',') } : {}), page: String(p) } })
}

const countText = computed(() => (total.value === 1 ? t('participants.list.countOne') : t('participants.list.count', { count: total.value })))

function rowActions(p: Participant) {
  return credentialRules(p.status, p.credential as Credential | undefined, mayOffboard.value)
}

async function credAction(p: Participant, status: 'REVOKED' | 'SUSPENDED' | 'VALID') {
  const id = p.credential?.credentialId
  if (!id) return
  try {
    await api.patchCredential(id, status, 'Changed by an operator in the participant list')
  } catch {
    /* the list is read again below and shows the real state */
  }
  await load()
}

function onClose(v: { reload: boolean; gone?: boolean; login?: boolean }) {
  const p = dialog.value?.participant
  dialog.value = null
  if (v.login) return app.auth?.login()
  if (!v.reload) {
    nextTick(() => focusOrg(p?.id))
    return
  }
  void (async () => {
    if (v.gone && p) rows.value = rows.value.filter((r) => r.id !== p.id)
    await load()
    await nextTick()
    if (v.gone) headingEl.value?.focus()
    else focusOrg(p?.id)
  })()
}
function focusOrg(id?: string) {
  const el = id ? (document.querySelector(`[data-testid="org-link-${id}"]`) as HTMLElement | null) : null
  ;(el ?? headingEl.value)?.focus()
}
</script>

<template>
  <section>
    <h1 ref="headingEl" tabindex="-1" class="mb-4 text-2xl font-bold" data-testid="list-heading">{{ t('participants.list.title') }}</h1>

    <div class="mb-3 flex flex-wrap items-start gap-3">
      <div class="relative" data-testid="filter-status">
        <span id="filter-label" class="mr-2 text-sm font-medium">{{ t('participants.filter.status.label') }}</span>
        <button
          type="button"
          data-testid="filter-toggle"
          :aria-label="t('participants.filter.status.aria')"
          aria-haspopup="listbox"
          :aria-expanded="filterOpen ? 'true' : 'false'"
          class="rounded border border-gray-700 bg-white px-2 py-1 text-sm"
          @click="filterOpen = !filterOpen"
          @keydown.esc="filterOpen = false"
        >
          {{ statuses.length ? statuses.map((s) => t('participants.status.' + s)).join(', ') : t('participants.filter.status.all') }}
        </button>
        <ul
          v-show="filterOpen"
          role="listbox"
          aria-multiselectable="true"
          :aria-label="t('participants.filter.status.aria')"
          data-testid="filter-options"
          class="absolute z-10 mt-1 w-48 rounded border border-gray-700 bg-white p-1 shadow"
          @keydown.esc="filterOpen = false"
        >
          <li
            v-for="s in STATUSES"
            :key="s"
            role="option"
            tabindex="0"
            :aria-selected="statuses.includes(s) ? 'true' : 'false'"
            :data-testid="`filter-option-${s}`"
            class="cursor-pointer rounded px-2 py-1 hover:bg-gray-100"
            @click="toggle(s)"
            @keydown.enter.prevent="toggle(s)"
            @keydown.space.prevent="toggle(s)"
          >
            <span aria-hidden="true">{{ statuses.includes(s) ? '[x]' : '[ ]' }}</span> {{ t('participants.status.' + s) }}
          </li>
        </ul>
      </div>
      <ul class="flex flex-wrap gap-2" data-testid="filter-chips">
        <li v-for="s in statuses" :key="s" class="flex items-center gap-1 rounded border border-gray-700 px-2 py-0.5 text-sm" :data-testid="`chip-${s}`">
          {{ t('participants.status.' + s) }}
          <button type="button" :aria-label="t('participants.filter.chip.remove.aria', { status: t('participants.status.' + s) })" :data-testid="`chip-remove-${s}`" @click="toggle(s)">x</button>
        </li>
      </ul>
      <button v-if="statuses.length" type="button" data-testid="filter-clear" class="rounded border border-gray-700 px-2 py-1 text-sm" @click="setFilter([])">{{ t('participants.filter.clear') }}</button>
    </div>

    <p v-if="parsed.dropped" role="status" data-testid="filter-dropped" class="mb-2 rounded border border-amber-800 bg-amber-50 p-2 text-sm">{{ t('participants.filter.invalidDropped') }}</p>

    <p v-if="state === 'loading'" data-testid="list-loading">{{ t('participants.list.loading') }}</p>
    <div v-else-if="state === 'error'" data-testid="list-error">
      <p>{{ t('participants.list.error') }}</p>
      <button type="button" data-testid="list-retry" class="rounded border border-gray-700 px-2 py-1" @click="load">{{ t('participants.list.retry') }}</button>
    </div>
    <template v-else>
      <p aria-live="polite" data-testid="list-count" class="mb-2 text-sm">{{ countText }}</p>
      <div v-if="rows.length === 0" data-testid="list-empty">
        <p>{{ statuses.length ? t('participants.list.emptyFiltered') : t('participants.list.empty') }}</p>
        <button v-if="statuses.length" type="button" data-testid="filter-clear-empty" class="mt-2 rounded border border-gray-700 px-2 py-1 text-sm" @click="setFilter([])">{{ t('participants.filter.clear') }}</button>
      </div>
      <table v-else class="w-full border-collapse text-left text-sm" data-testid="participant-table">
        <thead>
          <tr class="border-b border-gray-700">
            <th class="p-2">{{ t('participants.list.column.organisation') }}</th>
            <th class="p-2">{{ t('participants.list.column.id') }}</th>
            <th class="p-2">{{ t('participants.list.column.created') }}</th>
            <th class="p-2">{{ t('participants.list.column.status') }}</th>
            <th class="p-2">{{ t('participants.list.column.actions') }}</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="p in rows" :key="p.id" :data-testid="`participant-row-${p.id}`" :data-status="p.status" class="border-b border-gray-300 align-top">
            <td class="p-2">
              <router-link :to="{ name: 'detail', params: { participantId: p.id }, query: route.query }" :data-testid="`org-link-${p.id}`" class="text-blue-800 underline">{{ p.organization }}</router-link>
            </td>
            <td class="p-2">{{ p.id }}</td>
            <td class="p-2">{{ p.creationTimestamp ? new Date(p.creationTimestamp).toLocaleDateString() : '' }}</td>
            <td class="p-2"><StatusBadge :status="p.status" with-note /></td>
            <td class="p-2">
              <div class="flex flex-wrap gap-1" :data-testid="`actions-${p.id}`">
                <ActionButton v-if="rowActions(p).revoke.show" :label="t('participants.action.revoke')" :testid="`action-revoke-${p.id}`" :reason="rowActions(p).revoke.reason" :disabled="rowActions(p).revoke.disabled" @activate="credAction(p, 'REVOKED')" />
                <ActionButton v-if="rowActions(p).suspend.show" :label="t('participants.action.suspend')" :testid="`action-suspend-${p.id}`" :reason="rowActions(p).suspend.reason" :disabled="rowActions(p).suspend.disabled" @activate="credAction(p, 'SUSPENDED')" />
                <ActionButton v-if="rowActions(p).reactivate.show" :label="t('participants.action.reactivate')" :testid="`action-reactivate-${p.id}`" :reason="rowActions(p).reactivate.reason" :disabled="rowActions(p).reactivate.disabled" @activate="credAction(p, 'VALID')" />
                <ActionButton
                  v-if="mayOffboard && p.status === 'ACTIVE' && p.isAuthority === false"
                  :label="t('participants.action.offboard')"
                  :aria-label="t('participants.action.offboard.aria', { organization: p.organization })"
                  :testid="`action-offboard-${p.id}`"
                  danger
                  @activate="dialog = { participant: p, mode: 'confirm' }"
                />
                <ActionButton
                  v-if="mayOffboard && p.status === 'OFFBOARDING'"
                  :label="t('participants.action.repeatOffboard')"
                  :aria-label="t('participants.action.repeatOffboard.aria', { organization: p.organization })"
                  :testid="`action-repeat-${p.id}`"
                  @activate="dialog = { participant: p, mode: 'repeat' }"
                />
              </div>
            </td>
          </tr>
        </tbody>
      </table>

      <nav v-if="rows.length > 0" class="mt-3 flex items-center gap-3" data-testid="pager">
        <button type="button" data-testid="pager-prev" :disabled="page <= 1" class="rounded border border-gray-700 px-2 py-1 disabled:opacity-50" @click="goPage(page - 1)">{{ t('participants.pager.previous') }}</button>
        <span data-testid="pager-status">{{ t('participants.pager.status', { page, pageCount }) }}</span>
        <button type="button" data-testid="pager-next" :disabled="page >= pageCount" class="rounded border border-gray-700 px-2 py-1 disabled:opacity-50" @click="goPage(page + 1)">{{ t('participants.pager.next') }}</button>
      </nav>
    </template>

    <OffboardFlow v-if="dialog" :participant="dialog.participant" :mode="dialog.mode" @close="onClose" />
  </section>
</template>
