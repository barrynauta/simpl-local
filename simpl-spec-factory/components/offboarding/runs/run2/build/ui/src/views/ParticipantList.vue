<script setup lang="ts">
/** SC1 Participant list (changed): status column and filter, pager, Off-board and Repeat off-boarding. */
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { t } from '../lib/texts'
import { isOperator } from '../lib/auth'
import { STATUSES, type Participant, formatDateTime, listParticipants } from '../lib/api'
import OffboardDialog from '../components/OffboardDialog.vue'
import CredentialActions from '../components/CredentialActions.vue'

const route = useRoute()
const router = useRouter()

const loading = ref(true)
const failed = ref(false)
const rows = ref<Participant[]>([])
const total = ref(0)
const dropped = ref(false)
const dialog = ref<{ p: Participant; mode: 'offboard' | 'repeat' } | null>(null)
const heading = ref<HTMLElement | null>(null)

function chosen(): string[] {
  const raw = route.query.status
  const all = (Array.isArray(raw) ? raw : raw ? [raw] : []).filter((s): s is string => typeof s === 'string')
  return all
}
const statuses = computed(() => chosen().filter((s) => (STATUSES as readonly string[]).includes(s)))
const page = computed(() => {
  const n = Number(route.query.page ?? 1)
  return Number.isInteger(n) && n >= 1 ? n : 1
})
const pageCount = computed(() => Math.max(1, Math.ceil(total.value / 10)))

async function load(): Promise<void> {
  const raw = chosen()
  if (raw.some((s) => !(STATUSES as readonly string[]).includes(s))) {
    dropped.value = true
    await router.replace({ query: { ...route.query, status: statuses.value } })
    return
  }
  loading.value = true
  failed.value = false
  const a = await listParticipants(statuses.value, page.value - 1)
  loading.value = false
  if (a.status === 200 && a.body && Array.isArray(a.body.items)) {
    rows.value = a.body.items
    total.value = typeof a.body.total === 'number' ? a.body.total : a.body.items.length
  } else {
    failed.value = true
    rows.value = []
  }
}

watch(() => route.fullPath, load, { immediate: true })

function setStatuses(next: string[]) {
  void router.push({ query: { status: next, page: '1' } })
}
function toggle(s: string, on: boolean) {
  setStatuses(on ? [...statuses.value, s] : statuses.value.filter((x) => x !== s))
}
function goPage(n: number) {
  void router.push({ query: { ...route.query, page: String(n) } })
}

async function closed(removed: boolean) {
  const id = dialog.value?.p.id
  dialog.value = null
  await load()
  await nextTick()
  const link = id ? document.querySelector<HTMLElement>(`[data-org-link="${id}"]`) : null
  if (!removed && link) link.focus()
  else heading.value?.focus()
}

const operator = computed(() => isOperator())
</script>

<template>
  <section>
    <h1 ref="heading" tabindex="-1" class="mb-4 text-2xl font-semibold">{{ t('participants.list.title') }}</h1>
    <p v-if="dropped" role="status" class="mb-2 rounded bg-yellow-50 p-2">{{ t('participants.filter.invalidDropped') }}</p>

    <fieldset class="mb-4" :aria-label="t('participants.filter.status.aria')">
      <legend class="font-medium">{{ t('participants.filter.status.label') }}</legend>
      <div class="flex flex-wrap items-center gap-3">
        <label v-for="s in STATUSES" :key="s" class="inline-flex items-center gap-1">
          <input type="checkbox" :value="s" :checked="statuses.includes(s)" :data-status-option="s"
                 @change="toggle(s, ($event.target as HTMLInputElement).checked)" />
          {{ t(`participants.status.${s}`) }}
        </label>
        <span v-if="statuses.length === 0" class="text-gray-600">{{ t('participants.filter.status.all') }}</span>
        <span v-for="s in statuses" :key="`chip-${s}`" class="inline-flex items-center gap-1 rounded-full bg-gray-200 px-2" data-chip>
          {{ t(`participants.status.${s}`) }}
          <button type="button" :aria-label="t('participants.filter.chip.remove.aria', { status: t(`participants.status.${s}`) })"
                  @click="toggle(s, false)">×</button>
        </span>
        <button v-if="statuses.length > 0" type="button" class="underline" @click="setStatuses([])">{{ t('participants.filter.clear') }}</button>
      </div>
    </fieldset>

    <p v-if="loading" role="status">{{ t('participants.list.loading') }}</p>
    <div v-else-if="failed" role="alert">
      <p>{{ t('participants.list.error') }}</p>
      <button type="button" class="mt-2 rounded border px-3 py-1" @click="load">{{ t('participants.list.retry') }}</button>
    </div>
    <template v-else>
      <p aria-live="polite" class="mb-2 text-sm text-gray-700" data-testid="count">
        {{ total === 1 ? t('participants.list.countOne') : t('participants.list.count', { count: total }) }}
      </p>
      <div v-if="rows.length === 0">
        <p>{{ statuses.length ? t('participants.list.emptyFiltered') : t('participants.list.empty') }}</p>
        <button v-if="statuses.length" type="button" class="underline" @click="setStatuses([])">{{ t('participants.filter.clear') }}</button>
      </div>
      <table v-else class="w-full border-collapse bg-white text-left">
        <thead>
          <tr class="border-b">
            <th class="p-2">{{ t('participants.list.column.organisation') }}</th>
            <th class="p-2">{{ t('participants.list.column.id') }}</th>
            <th class="p-2">{{ t('participants.list.column.created') }}</th>
            <th class="p-2">{{ t('participants.list.column.status') }}</th>
            <th class="p-2">{{ t('participants.list.column.actions') }}</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="p in rows" :key="p.id" class="border-b" :data-participant-id="p.id">
            <td class="p-2">
              <RouterLink :to="{ path: `/identity-provider/participants/${p.id}`, query: route.query }" :data-org-link="p.id" class="text-blue-800 underline">
                {{ p.organization }}
              </RouterLink>
            </td>
            <td class="p-2 font-mono text-sm">{{ p.id }}</td>
            <td class="p-2">{{ formatDateTime(p.creationTimestamp) }}</td>
            <td class="p-2" data-testid="status-cell">
              {{ t(`participants.status.${p.status}`) }}
              <span v-if="p.status === 'OFFBOARDING'" class="block text-sm text-gray-600">{{ t('participants.status.OFFBOARDING.note') }}</span>
            </td>
            <td class="p-2">
              <span v-if="operator" class="inline-flex flex-wrap gap-1">
                <CredentialActions :status="p.status" :uid="`row-${p.id}`"
                                   :suspended="(p as unknown as { credential?: { status?: string } }).credential?.status === 'SUSPENDED'" />
                <button v-if="p.status === 'ACTIVE' && p.isAuthority === false" type="button" class="rounded bg-red-700 px-2 py-1 text-sm text-white"
                        :aria-label="t('participants.action.offboard.aria', { organization: p.organization })" data-action="offboard"
                        @click="dialog = { p, mode: 'offboard' }">{{ t('participants.action.offboard') }}</button>
                <button v-if="p.status === 'OFFBOARDING'" type="button" class="rounded bg-red-700 px-2 py-1 text-sm text-white"
                        :aria-label="t('participants.action.repeatOffboard.aria', { organization: p.organization })" data-action="repeat"
                        @click="dialog = { p, mode: 'repeat' }">{{ t('participants.action.repeatOffboard') }}</button>
              </span>
            </td>
          </tr>
        </tbody>
      </table>
      <nav v-if="rows.length > 0" class="mt-3 flex items-center gap-3" aria-label="Pages">
        <button type="button" class="rounded border px-3 py-1 disabled:opacity-50" :disabled="page <= 1" @click="goPage(page - 1)">{{ t('participants.pager.previous') }}</button>
        <span data-testid="pager-status">{{ t('participants.pager.status', { page, pageCount }) }}</span>
        <button type="button" class="rounded border px-3 py-1 disabled:opacity-50" :disabled="page >= pageCount" @click="goPage(page + 1)">{{ t('participants.pager.next') }}</button>
      </nav>
    </template>
    <OffboardDialog v-if="dialog" :participant="dialog.p" :mode="dialog.mode" @close="closed" />
  </section>
</template>
