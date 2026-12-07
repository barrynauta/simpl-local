<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ParticipantActions from '../components/ParticipantActions.vue'
import OffboardDialog from '../components/OffboardDialog.vue'
import { t, fmtDate } from '../texts'
import { btn } from '../ui'
import { STATUSES, type CloseInfo, type Participant, type Status } from '../types'
import { PAGE_SIZE, pageCount, parsePage, parseStatusesParam } from '../rules'
import { listParticipants } from '../api'
import { login, session } from '../auth'

const route = useRoute()
const router = useRouter()

const items = ref<Participant[]>([])
const total = ref(0)
const loading = ref(true)
const loadError = ref(false)
const note = ref(false)
const actionError = ref('')
const heading = ref<HTMLElement | null>(null)
const dialog = ref<{ participant: Participant; mode: 'confirm' | 'repeat' } | null>(null)

const statuses = ref<Status[]>([])
const page = ref(1)
const pages = computed(() => pageCount(total.value))
const canOffboard = computed(() => session.canOffboard)

function queryFor(s: Status[], p: number) {
  const q: Record<string, string | string[]> = {}
  if (s.length) q.statuses = s
  if (p > 1) q.page = String(p)
  return q
}

async function load() {
  loading.value = true
  loadError.value = false
  try {
    const res = await listParticipants(page.value - 1, PAGE_SIZE, statuses.value)
    if (res.status === 401) return await login()
    if (res.status !== 200 || !res.body) throw new Error('list')
    items.value = res.body.items ?? []
    total.value = res.body.total ?? items.value.length
    if (!items.value.length && page.value > 1 && total.value > 0) {
      await router.replace({ query: queryFor(statuses.value, pageCount(total.value)) })
    }
  } catch {
    loadError.value = true
  } finally {
    loading.value = false
  }
}

watch(
  () => route.fullPath,
  async () => {
    if (route.name !== 'list') return
    const parsed = parseStatusesParam(route.query.statuses)
    const p = parsePage(route.query.page)
    if (parsed.dropped.length) {
      note.value = true
      await router.replace({ query: queryFor(parsed.valid, p) })
      return
    }
    statuses.value = parsed.valid
    page.value = p
    await load()
  },
  { immediate: true },
)

function setStatuses(next: Status[]) {
  note.value = false
  void router.push({ query: queryFor(next, 1) })
}
function toggleStatus(s: Status) {
  setStatuses(statuses.value.includes(s) ? statuses.value.filter((x) => x !== s) : STATUSES.filter((x) => x === s || statuses.value.includes(x)))
}
function goPage(p: number) {
  note.value = false
  void router.push({ query: queryFor(statuses.value, p) })
}

const detailQuery = computed(() => queryFor(statuses.value, page.value))

async function onClose(info: CloseInfo) {
  const id = dialog.value?.participant.id
  dialog.value = null
  if (info.login) return await login()
  if (info.reload) await load()
  await nextTick()
  const link = id ? document.querySelector<HTMLElement>(`[data-testid="org-link-${id}"]`) : null
  if (link) link.focus()
  else heading.value?.focus()
}
</script>

<template>
  <section>
    <h1 ref="heading" tabindex="-1" class="text-2xl font-bold" data-testid="list-heading">{{ t('participants.list.title') }}</h1>

    <div class="mt-4 flex flex-wrap items-start gap-4">
      <fieldset role="group" :aria-label="t('participants.filter.status.aria')" data-testid="status-filter" class="rounded border border-slate-300 bg-white p-3">
        <legend class="px-1 text-sm font-medium">{{ t('participants.filter.status.label') }}</legend>
        <p v-if="!statuses.length" class="text-sm text-slate-700" data-testid="filter-all">{{ t('participants.filter.status.all') }}</p>
        <div class="flex flex-wrap gap-3">
          <label v-for="s in STATUSES" :key="s" class="flex items-center gap-1">
            <input type="checkbox" :data-testid="'filter-option-' + s" :checked="statuses.includes(s)" @change="toggleStatus(s)" />
            {{ t('participants.status.' + s) }}
          </label>
        </div>
        <ul v-if="statuses.length" class="mt-2 flex flex-wrap gap-2" data-testid="filter-chips">
          <li v-for="s in statuses" :key="s" class="inline-flex items-center gap-1 rounded-full border border-slate-500 px-2 py-0.5 text-sm">
            {{ t('participants.status.' + s) }}
            <button type="button" :data-testid="'chip-remove-' + s" :aria-label="t('participants.filter.chip.remove.aria', { status: t('participants.status.' + s) })" @click="setStatuses(statuses.filter((x) => x !== s))">x</button>
          </li>
        </ul>
        <button v-if="statuses.length" type="button" data-testid="filter-clear" :class="[btn, 'mt-2']" @click="setStatuses([])">{{ t('participants.filter.clear') }}</button>
      </fieldset>
      <p v-if="note" role="status" data-testid="filter-note" class="rounded border border-amber-600 bg-amber-50 p-2">{{ t('participants.filter.invalidDropped') }}</p>
    </div>

    <p v-if="actionError" role="alert" data-testid="action-error" class="mt-3 text-red-800">{{ actionError }}</p>

    <p class="mt-4" aria-live="polite" data-testid="result-count">
      <template v-if="!loading && !loadError">{{ total === 1 ? t('participants.list.countOne') : t('participants.list.count', { count: total }) }}</template>
    </p>

    <p v-if="loading" data-testid="list-loading">{{ t('participants.list.loading') }}</p>
    <div v-else-if="loadError" data-testid="list-error">
      <p role="alert">{{ t('participants.list.error') }}</p>
      <button type="button" data-testid="list-retry" :class="btn" @click="load">{{ t('participants.list.retry') }}</button>
    </div>
    <div v-else-if="!items.length" data-testid="list-empty">
      <p>{{ statuses.length ? t('participants.list.emptyFiltered') : t('participants.list.empty') }}</p>
    </div>
    <template v-else>
      <table class="mt-2 w-full border-collapse bg-white text-left" data-testid="participant-table">
        <thead>
          <tr class="border-b border-slate-400">
            <th scope="col" class="p-2">{{ t('participants.list.column.organisation') }}</th>
            <th scope="col" class="p-2">{{ t('participants.list.column.id') }}</th>
            <th scope="col" class="p-2">{{ t('participants.list.column.created') }}</th>
            <th scope="col" class="p-2">{{ t('participants.list.column.status') }}</th>
            <th scope="col" class="p-2">{{ t('participants.list.column.actions') }}</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="p in items" :key="p.id" :data-testid="'participant-row-' + p.id" :data-status="p.status" class="border-b border-slate-200 align-top">
            <td class="p-2">
              <router-link :to="{ path: '/identity-provider/participants/' + p.id, query: detailQuery }" :data-testid="'org-link-' + p.id" class="text-blue-800 underline">{{ p.organization }}</router-link>
            </td>
            <td class="p-2 font-mono text-sm" data-testid="cell-id">{{ p.id }}</td>
            <td class="p-2" data-testid="cell-created">{{ fmtDate(p.creationTimestamp) }}</td>
            <td class="p-2" data-testid="cell-status">
              <span class="rounded border border-slate-500 px-2 py-0.5" :data-status="p.status">{{ t('participants.status.' + p.status) }}</span>
              <span v-if="p.status === 'OFFBOARDING'" class="block text-sm" data-testid="status-note">{{ t('participants.status.OFFBOARDING.note') }}</span>
            </td>
            <td class="p-2">
              <ParticipantActions
                :participant="p"
                :can-offboard="canOffboard"
                variant="list"
                @offboard="dialog = { participant: p, mode: 'confirm' }"
                @repeat="dialog = { participant: p, mode: 'repeat' }"
                @changed="load"
                @error="actionError = $event"
              />
            </td>
          </tr>
        </tbody>
      </table>
      <nav class="mt-4 flex items-center gap-3" data-testid="pager" aria-label="Pager">
        <button type="button" data-testid="pager-previous" :class="btn" :disabled="page <= 1" @click="goPage(page - 1)">{{ t('participants.pager.previous') }}</button>
        <span data-testid="pager-status">{{ t('participants.pager.status', { page, pageCount: pages }) }}</span>
        <button type="button" data-testid="pager-next" :class="btn" :disabled="page >= pages" @click="goPage(page + 1)">{{ t('participants.pager.next') }}</button>
      </nav>
    </template>

    <OffboardDialog v-if="dialog" :participant="dialog.participant" :mode="dialog.mode" :me="session.sub" @close="onClose" />
  </section>
</template>
