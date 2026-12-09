<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { t } from '../lib/texts'
import { api, type Participant } from '../lib/api'
import { isOperator } from '../lib/auth'
import { buildListQuery, pageCount as countPages, parsePage, parseStatuses } from '../lib/filter'
import { formatDate } from '../lib/format'
import { uiState } from '../lib/state'
import ActionButton from '../components/ActionButton.vue'
import StatusBadge from '../components/StatusBadge.vue'
import StatusFilter from '../components/StatusFilter.vue'
import PagerBar from '../components/PagerBar.vue'
import OffboardingDialog, { type DialogParticipant } from '../components/OffboardingDialog.vue'

// SC1 participant list (SCREENS.md): status column and filter, pager, Off-board and Repeat off-boarding.
const route = useRoute()
const router = useRouter()
const operator = computed(() => isOperator())

const statuses = ref<string[]>([])
const page = ref(1)
const droppedNote = ref(false)
const loading = ref(true)
const loadError = ref(false)
const items = ref<Participant[]>([])
const total = ref(0)
const headingEl = ref<HTMLElement | null>(null)
const dialog = ref<{ participant: DialogParticipant; start: 'offboard' | 'repeat' } | null>(null)

const visibleItems = computed(() => items.value.filter((p) => !uiState.goneIds.has(p.id)))
const pages = computed(() => countPages(total.value))
const countText = computed(() => (total.value === 1 ? t('participants.list.countOne') : t('participants.list.count', { count: total.value })))

async function load() {
  loading.value = true
  loadError.value = false
  try {
    const answer = await api.listParticipants(statuses.value, page.value)
    if (!answer.ok || !answer.body) throw new Error(`list answered ${answer.status}`)
    items.value = answer.body.items ?? []
    const gone = items.value.filter((p) => uiState.goneIds.has(p.id)).length
    total.value = (typeof answer.body.total === 'number' ? answer.body.total : items.value.length) - gone
  } catch {
    loadError.value = true
    items.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
  if (uiState.focusListHeading) {
    uiState.focusListHeading = false
    await nextTick()
    headingEl.value?.focus()
  }
}

watch(
  () => [route.query.statuses, route.query.page],
  async () => {
    const parsed = parseStatuses(route.query.statuses as string | string[] | undefined)
    const parsedPage = parsePage(route.query.page as string | undefined)
    if (parsed.dropped) {
      // drop unknown values before the call, show the note (OFFB-20 AC11, m33)
      droppedNote.value = true
      await router.replace({ query: buildListQuery(parsed.statuses, parsedPage) })
      return
    }
    statuses.value = parsed.statuses
    page.value = parsedPage
    await load()
  },
  { immediate: true },
)

function setFilter(next: string[]) {
  droppedNote.value = false
  void router.push({ query: buildListQuery(next, 1) })
}
function goToPage(next: number) {
  void router.push({ query: buildListQuery(statuses.value, next) })
}

function credentialStatus(p: Participant): string | undefined {
  return p.credential?.status ?? p.agents?.[0]?.credentialStatus
}
function credentialId(p: Participant): string | undefined {
  return p.credential?.credentialId ?? p.agents?.[0]?.credentialId
}
function revokeReason(p: Participant) {
  return p.status === 'OFFBOARDED' ? t('participants.action.disabled.offboarded') : null
}
function padlockReason(p: Participant) {
  if (p.status === 'OFFBOARDED') return t('participants.action.disabled.offboarded')
  if (p.status === 'OFFBOARDING') return t('participants.action.disabled.offboarding')
  return null
}
async function credentialAction(p: Participant, status: 'REVOKED' | 'SUSPENDED' | 'VALID', labelKey: string) {
  const id = credentialId(p)
  if (!id) return
  try {
    await api.updateCredential(id, status, t(labelKey))
  } finally {
    await load()
  }
}

function openDialog(p: Participant, start: 'offboard' | 'repeat') {
  dialog.value = { participant: { id: p.id, organization: p.organization, status: p.status, isAuthority: p.isAuthority }, start }
}
async function onDialogClosed(outcome: { changed: boolean; gone: boolean }) {
  const id = dialog.value?.participant.id
  dialog.value = null
  if (outcome.changed) await load() // P6: read again with the same filter
  await nextTick()
  const link = id && !outcome.gone ? document.getElementById(`org-${id}`) : null
  if (link) link.focus()
  else headingEl.value?.focus()
}
</script>

<template>
  <section>
    <h1 ref="headingEl" tabindex="-1" class="text-2xl font-bold focus:outline-none" data-list-heading>{{ t('participants.list.title') }}</h1>

    <div class="mt-4">
      <StatusFilter :model-value="statuses" @update:model-value="setFilter" />
      <p v-if="droppedNote" role="status" class="mt-2 rounded border border-amber-800 bg-amber-50 p-2 text-sm" data-invalid-dropped>
        {{ t('participants.filter.invalidDropped') }}
      </p>
    </div>

    <p v-if="loading" role="status" class="mt-4">{{ t('participants.list.loading') }}</p>
    <div v-else-if="loadError" class="mt-4">
      <p role="alert">{{ t('participants.list.error') }}</p>
      <button type="button" class="mt-2 rounded border border-gray-600 px-3 py-1.5 text-sm" @click="load">{{ t('participants.list.retry') }}</button>
    </div>
    <template v-else>
      <p class="mt-4 text-sm" aria-live="polite" data-list-count>{{ countText }}</p>
      <div v-if="!visibleItems.length" class="mt-2">
        <p data-list-empty>{{ statuses.length ? t('participants.list.emptyFiltered') : t('participants.list.empty') }}</p>
        <button v-if="statuses.length" type="button" class="mt-2 text-sm text-blue-800 underline" @click="setFilter([])">
          {{ t('participants.filter.clear') }}
        </button>
      </div>
      <template v-else>
        <div class="mt-2 overflow-x-auto">
          <table class="w-full border-collapse text-left text-sm">
            <thead>
              <tr class="border-b border-gray-600">
                <th scope="col" class="p-2">{{ t('participants.list.column.organisation') }}</th>
                <th scope="col" class="p-2">{{ t('participants.list.column.id') }}</th>
                <th scope="col" class="p-2">{{ t('participants.list.column.created') }}</th>
                <th scope="col" class="p-2">{{ t('participants.list.column.status') }}</th>
                <th scope="col" class="p-2">{{ t('participants.list.column.actions') }}</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="p in visibleItems" :key="p.id" class="border-b border-gray-300 align-top" :data-participant-id="p.id">
                <td class="p-2">
                  <RouterLink
                    :id="`org-${p.id}`"
                    :to="{ name: 'participant', params: { participantId: p.id }, query: route.query }"
                    class="text-blue-800 underline focus:outline-none focus-visible:ring-2 focus-visible:ring-blue-700"
                  >
                    {{ p.organization }}
                  </RouterLink>
                </td>
                <td class="p-2 font-mono text-xs">{{ p.id }}</td>
                <td class="p-2">{{ formatDate(p.creationTimestamp) }}</td>
                <td class="p-2"><StatusBadge :status="p.status" note /></td>
                <td class="p-2">
                  <div v-if="operator" class="flex flex-wrap gap-2">
                    <ActionButton :label="t('participants.action.revoke')" :disabled-reason="revokeReason(p)" @click="credentialAction(p, 'REVOKED', 'participants.action.revoke')" />
                    <ActionButton
                      v-if="credentialStatus(p) === 'SUSPENDED'"
                      :label="t('participants.action.reactivate')"
                      :disabled-reason="padlockReason(p)"
                      @click="credentialAction(p, 'VALID', 'participants.action.reactivate')"
                    />
                    <ActionButton
                      v-else
                      :label="t('participants.action.suspend')"
                      :disabled-reason="padlockReason(p)"
                      @click="credentialAction(p, 'SUSPENDED', 'participants.action.suspend')"
                    />
                    <ActionButton
                      v-if="p.status === 'ACTIVE' && p.isAuthority === false"
                      variant="danger"
                      :label="t('participants.action.offboard')"
                      :aria-label="t('participants.action.offboard.aria', { organization: p.organization })"
                      @click="openDialog(p, 'offboard')"
                    />
                    <ActionButton
                      v-else-if="p.status === 'OFFBOARDING'"
                      variant="danger"
                      :label="t('participants.action.repeatOffboard')"
                      :aria-label="t('participants.action.repeatOffboard.aria', { organization: p.organization })"
                      @click="openDialog(p, 'repeat')"
                    />
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <PagerBar :page="page" :page-count="pages" @go="goToPage" />
      </template>
    </template>

    <OffboardingDialog v-if="dialog" :participant="dialog.participant" :start="dialog.start" @closed="onDialogClosed" />
  </section>
</template>
