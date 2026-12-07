<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import ProgressBar from 'primevue/progressbar'
import Button from 'primevue/button'
import { t } from '../texts'
import { app } from '../state'
import { ApiError } from '../api/http'
import { errorTextKey } from '../api/errors'
import type { Reread } from '../api/errors'
import * as api from '../api/client'
import type { CheckOutcome, ForcedRequest, Offboarding } from '../api/types'
import ChecksTable from './ChecksTable.vue'

type View = 'confirm' | 'running' | 'result' | 'error' | 'forcedRequest' | 'forcedSent' | 'review' | 'cancelled'

const props = defineProps<{
  participant: { id: string; organization: string; status: string }
  mode: 'confirm' | 'repeat' | 'review'
  request?: ForcedRequest
}>()
const emit = defineEmits<{ (e: 'close', v: { reload: boolean; gone?: boolean; login?: boolean }): void }>()

const org = computed(() => props.participant.organization)
const view = ref<View>(props.mode === 'review' ? 'review' : 'confirm')
const isRepeat = ref(props.mode === 'repeat')
const runningRepeat = ref(false)
const reason = ref('')
const touched = ref(false)
const busy = ref(false)
const attempt = ref<Offboarding | null>(null)
const sent = ref<ForcedRequest | null>(null)
const errKey = ref('')
const errInstance = ref<string | undefined>()
const errStatus = ref<string | null>(null)
const errUnreadable = ref(false)
const errIs401 = ref(false)
const errGone = ref(false)
const reviewChecks = ref<CheckOutcome[]>([])

const dialogEl = ref<HTMLElement | null>(null)
const headingEl = ref<HTMLElement | null>(null)
const cancelBtn = ref<HTMLElement | null>(null)
const closeBtn = ref<HTMLElement | null>(null)

const reasonValid = computed(() => reason.value.length >= 20 && reason.value.length <= 2000 && /\S/.test(reason.value))
const showReasonError = computed(() => touched.value && !reasonValid.value)
const isOwn = computed(() => !!props.request && !!app.auth && app.auth.user.ids.includes(props.request.requestedBy))
const isForcedDialog = computed(() => ['forcedRequest', 'forcedSent', 'review', 'cancelled'].includes(view.value))
const canRepeat = computed(() => errStatus.value === 'OFFBOARDING')

const title = computed(() => {
  switch (view.value) {
    case 'confirm':
      return isRepeat.value ? t('offb.confirmRepeat.title', { organization: org.value }) : t('offb.confirm.title', { organization: org.value })
    case 'running':
      return t('offb.running.title', { organization: org.value })
    case 'forcedRequest':
      return t('offb.forced.request.title', { organization: org.value })
    case 'forcedSent':
    case 'review':
    case 'cancelled':
      return t('offb.forced.review.title', { organization: org.value })
    default:
      return t('offb.result.title', { organization: org.value })
  }
})

const hasNotPossible = computed(() => !!attempt.value?.checks.some((c) => c.outcome === 'NOT_POSSIBLE'))
const hasFailed = computed(() => !!attempt.value?.checks.some((c) => c.outcome === 'FAILED'))
const forcedOffer = computed(() => attempt.value?.result === 'STOPPED' && hasNotPossible.value && !hasFailed.value)
const forcedInfo = computed(() => {
  const a = attempt.value
  if (a?.forcedRequest) return a.forcedRequest
  if (props.request) return { requestedBy: props.request.requestedBy, confirmedBy: a ? (app.auth?.user.userName ?? '') : '', reason: props.request.reason }
  return null
})

function focusFor(v: View) {
  nextTick(() => {
    const el =
      v === 'confirm' || v === 'forcedRequest' ? cancelBtn.value : v === 'running' ? dialogEl.value : v === 'review' ? closeBtn.value : headingEl.value
    el?.focus()
  })
}
watch(view, (v) => focusFor(v))
onMounted(() => {
  focusFor(view.value)
  if (props.mode === 'review' && props.request) {
    api
      .getOffboarding(props.participant.id, props.request.basedOnOffboardingId)
      .then((o) => (reviewChecks.value = o.checks ?? []))
      .catch(() => undefined)
  }
})

async function run(op: () => Promise<Offboarding>, name: 'offboard' | 'forcedConfirm', repeat: boolean) {
  runningRepeat.value = repeat
  view.value = 'running'
  app.running = true
  try {
    const res = await op()
    if (!res || !['COMPLETED', 'FORCED', 'STOPPED', 'INTERRUPTED'].includes(res.result)) {
      await fail(new ApiError(201, null), name)
    } else {
      attempt.value = res
      view.value = 'result'
    }
  } catch (e) {
    await fail(e, name)
  } finally {
    app.running = false
    busy.value = false
  }
}

async function fail(e: unknown, op: 'offboard' | 'forcedCreate' | 'forcedConfirm' | 'forcedCancel') {
  const status = e instanceof ApiError ? e.status : 0
  errIs401.value = status === 401
  errGone.value = status === 404
  errInstance.value = e instanceof ApiError ? e.instance : undefined
  errStatus.value = null
  errUnreadable.value = false
  let reread: Reread | null = null
  if (!errIs401.value && !errGone.value) {
    try {
      const p = await api.getParticipant(props.participant.id)
      reread = { status: p.status, isAuthority: p.isAuthority }
      errStatus.value = p.status
    } catch {
      errUnreadable.value = true
    }
  }
  errKey.value = errorTextKey(e, { operation: op, reread })
  view.value = 'error'
}

function submitOffboard() {
  touched.value = true
  if (!reasonValid.value || busy.value) return
  busy.value = true
  void run(() => api.offboardParticipant(props.participant.id, reason.value), 'offboard', isRepeat.value)
}

async function sendRequest() {
  touched.value = true
  if (!reasonValid.value || busy.value) return
  busy.value = true
  try {
    sent.value = await api.createForcedRequest(props.participant.id, reason.value)
    view.value = 'forcedSent'
  } catch (e) {
    await fail(e, 'forcedCreate')
  } finally {
    busy.value = false
  }
}

function confirmForced() {
  if (!props.request || busy.value) return
  busy.value = true
  void run(() => api.confirmForcedRequest(props.participant.id, props.request!.id), 'forcedConfirm', false)
}

async function cancelRequest() {
  const r = props.request
  if (!r || busy.value) return
  busy.value = true
  try {
    await api.cancelForcedRequest(props.participant.id, r.id)
    view.value = 'cancelled'
  } catch (e) {
    await fail(e, 'forcedCancel')
  } finally {
    busy.value = false
  }
}

function startRepeat() {
  isRepeat.value = true
  reason.value = ''
  touched.value = false
  busy.value = false
  view.value = 'confirm'
}

function startForcedRequest() {
  reason.value = ''
  touched.value = false
  view.value = 'forcedRequest'
}

function backToStopped() {
  reason.value = ''
  touched.value = false
  view.value = 'result'
}

function closeDialog() {
  if (view.value === 'running') return
  if (view.value === 'confirm') return emit('close', { reload: false })
  if (view.value === 'error') return emit('close', { reload: true, gone: errGone.value, login: errIs401.value })
  emit('close', { reload: true })
}

function onEscape() {
  if (view.value === 'running') return
  if (view.value === 'forcedRequest') return backToStopped()
  closeDialog()
}

function onKeydown(ev: KeyboardEvent) {
  if (ev.key === 'Escape') {
    ev.preventDefault()
    ev.stopPropagation()
    onEscape()
    return
  }
  if (ev.key !== 'Tab' || !dialogEl.value) return
  const nodes = Array.from(dialogEl.value.querySelectorAll<HTMLElement>('button:not([disabled]), textarea, [tabindex="0"]'))
  if (nodes.length === 0) {
    ev.preventDefault()
    dialogEl.value.focus()
    return
  }
  const first = nodes[0]
  const last = nodes[nodes.length - 1]
  const active = document.activeElement
  if (ev.shiftKey && (active === first || active === dialogEl.value || active === headingEl.value)) {
    ev.preventDefault()
    last.focus()
  } else if (!ev.shiftKey && active === last) {
    ev.preventDefault()
    first.focus()
  }
}

function fmt(ts: string | undefined): string {
  return ts ? new Date(ts).toLocaleString() : ''
}
const statusNow = computed(() => t('participants.status.' + (attempt.value?.participant.status ?? '')))
const describedBy = computed(() => (view.value === 'confirm' ? (isRepeat.value ? 'd-repeat-intro d-final' : 'd-intro d-final') : undefined))
</script>

<template>
  <div class="fixed inset-0 z-40 flex items-center justify-center bg-black/50 p-4">
    <div
      ref="dialogEl"
      role="dialog"
      aria-modal="true"
      aria-labelledby="dlg-title"
      :aria-describedby="describedBy"
      tabindex="-1"
      :data-testid="isForcedDialog ? 'dialog-forced' : 'dialog-offboard'"
      :data-view="view"
      class="max-h-full w-full max-w-xl overflow-auto rounded bg-white p-5 shadow-xl"
      @keydown="onKeydown"
    >
      <h2 id="dlg-title" class="mb-3 text-lg font-bold" data-testid="dialog-title">{{ title }}</h2>

      <!-- D1.1, D1.2 -->
      <form v-if="view === 'confirm'" class="space-y-3" @submit.prevent="submitOffboard">
        <template v-if="!isRepeat">
          <p id="d-intro">{{ t('offb.confirm.intro', { organization: org }) }}</p>
          <p>{{ t('offb.confirm.checks') }}</p>
          <p>{{ t('offb.confirm.effects') }}</p>
        </template>
        <template v-else>
          <p id="d-repeat-intro">{{ t('offb.confirmRepeat.intro', { organization: org }) }}</p>
          <p>{{ t('offb.confirmRepeat.effects') }}</p>
        </template>
        <p id="d-final" class="font-semibold">{{ t('offb.confirm.final') }}</p>
        <p data-testid="participant-id">{{ t('offb.confirm.participantId', { participantId: participant.id }) }}</p>
        <div>
          <label for="reason" class="block font-medium">{{ t('offb.confirm.reason.label') }}</label>
          <p id="reason-help" class="text-sm text-gray-700">{{ t('offb.confirm.reason.help') }}</p>
          <textarea
            id="reason"
            v-model="reason"
            data-testid="reason-input"
            rows="3"
            maxlength="2000"
            class="w-full rounded border border-gray-600 p-2"
            :aria-invalid="showReasonError ? 'true' : undefined"
            :aria-describedby="showReasonError ? 'reason-help reason-error' : 'reason-help'"
            @blur="touched = true"
          ></textarea>
          <p v-if="showReasonError" id="reason-error" data-testid="reason-error" class="text-sm text-red-800">{{ t('offb.confirm.reason.error') }}</p>
        </div>
        <div class="flex justify-end gap-2">
          <button ref="cancelBtn" type="button" data-testid="cancel" class="rounded border border-gray-700 px-3 py-1" @click="emit('close', { reload: false })">
            {{ t('offb.confirm.cancel') }}
          </button>
          <Button
            type="submit"
            data-testid="submit"
            :disabled="!reasonValid || busy"
            :label="isRepeat ? t('offb.confirmRepeat.submit') : t('offb.confirm.submit')"
            class="rounded border border-red-900 bg-red-700 px-3 py-1 text-white disabled:opacity-50"
          />
        </div>
      </form>

      <!-- D1.3 -->
      <div v-else-if="view === 'running'" class="space-y-3" data-testid="running">
        <div role="status" data-testid="running-status">
          <span class="sr-only">{{ t('offb.running.aria') }}</span>
          <p>{{ runningRepeat ? t('offb.running.bodyRepeat') : t('offb.running.body') }}</p>
        </div>
        <ProgressBar mode="indeterminate" :aria-label="t('offb.running.aria')" class="h-2 w-full overflow-hidden rounded bg-gray-200" data-testid="running-progress" />
        <p>{{ t('offb.running.keepOpen') }}</p>
      </div>

      <!-- D1.4 to D1.6, D1.8 -->
      <div v-else-if="view === 'result' && attempt" class="space-y-3" data-testid="result" :data-result="attempt.result">
        <h3 ref="headingEl" tabindex="-1" aria-live="polite" class="text-base font-bold" data-testid="result-heading">
          <template v-if="attempt.result === 'COMPLETED'">{{ t('offb.result.completed.heading', { organization: org }) }}</template>
          <template v-else-if="attempt.result === 'FORCED'">{{ t('offb.result.forced.heading', { organization: org }) }}</template>
          <template v-else-if="attempt.result === 'STOPPED'">{{ t('offb.result.stopped.heading') }}</template>
          <template v-else>{{ t('offb.result.interrupted.heading') }}</template>
        </h3>
        <p data-testid="result-body">
          <template v-if="attempt.result === 'COMPLETED'">{{ t('offb.result.completed.body', { organization: org }) }}</template>
          <template v-else-if="attempt.result === 'FORCED'">{{ t('offb.result.forced.body') }}</template>
          <template v-else-if="attempt.result === 'STOPPED'">{{ t('offb.result.stopped.body', { organization: org }) }}</template>
          <template v-else>{{ t('offb.result.interrupted.body', { organization: org }) }}</template>
        </p>
        <div v-if="attempt.result === 'FORCED' && forcedInfo" data-testid="forced-who">
          <p>{{ t('offb.forced.requestedBy', { requestedBy: forcedInfo.requestedBy }) }}</p>
          <p>{{ t('offb.forced.confirmedBy', { confirmedBy: forcedInfo.confirmedBy }) }}</p>
          <p>{{ t('offb.forced.reason', { reason: forcedInfo.reason }) }}</p>
        </div>
        <p data-testid="status-now">{{ t('offb.result.statusNow', { status: statusNow }) }}</p>
        <ChecksTable :checks="attempt.checks ?? []" />
        <div v-if="attempt.result !== 'STOPPED'" class="space-y-1">
          <p data-testid="revoked-count">{{ t('offb.result.revokedCredentials', { revokedCredentials: attempt.revokedCredentials }) }}</p>
          <p data-testid="disabled-count">{{ t('offb.result.disabledAccounts', { disabledAccounts: attempt.disabledAccounts }) }}</p>
          <template v-if="attempt.result === 'INTERRUPTED'">
            <p v-if="attempt.failedRevocations > 0" data-testid="failed-revocations">{{ t('offb.result.failedRevocations', { failedRevocations: attempt.failedRevocations }) }}</p>
            <p v-if="attempt.failedAccounts > 0" data-testid="failed-accounts">{{ t('offb.result.failedAccounts', { failedAccounts: attempt.failedAccounts }) }}</p>
          </template>
        </div>
        <p v-if="(attempt.result === 'COMPLETED' || attempt.result === 'FORCED') && attempt.notification && attempt.notification !== 'NOT_APPLICABLE'" data-testid="notification">
          {{ t('offb.result.notification.label') }}: {{ t(`offb.result.notification.${attempt.notification}`) }}
        </p>
        <template v-if="attempt.result === 'STOPPED'">
          <p v-if="hasFailed" data-testid="next-failed">{{ t('offb.result.stopped.next.failed') }}</p>
          <p v-if="hasNotPossible" data-testid="next-not-possible">{{ t('offb.result.stopped.next.notPossible') }}</p>
          <p v-if="forcedOffer" data-testid="forced-hint">{{ t('offb.result.stopped.forcedHint') }}</p>
        </template>
        <p data-testid="reference">{{ t('offb.result.reference', { offboardingId: attempt.id }) }}</p>
        <div class="flex justify-end gap-2">
          <button v-if="attempt.result === 'INTERRUPTED'" type="button" data-testid="repeat" class="rounded border border-gray-700 px-3 py-1" @click="startRepeat">
            {{ t('offb.result.repeat') }}
          </button>
          <button v-if="forcedOffer" type="button" data-testid="request-forced" class="rounded border border-gray-700 px-3 py-1" @click="startForcedRequest">
            {{ t('offb.result.requestForced') }}
          </button>
          <button type="button" data-testid="close" class="rounded border border-gray-700 bg-white px-3 py-1" @click="closeDialog">{{ t('offb.result.close') }}</button>
        </div>
      </div>

      <!-- D1.7 and D2 errors -->
      <div v-else-if="view === 'error'" class="space-y-3" data-testid="error" role="alert">
        <h3 ref="headingEl" tabindex="-1" class="text-base font-bold" data-testid="result-heading">{{ t('offb.error.heading') }}</h3>
        <p data-testid="error-text" :data-error-key="errKey">{{ t(errKey, { organization: org }) }}</p>
        <p v-if="errStatus" data-testid="status-now">{{ t('offb.result.statusNow', { status: t('participants.status.' + errStatus) }) }}</p>
        <p v-else-if="errUnreadable" data-testid="status-unreadable">{{ t('participants.status.unreadable', { organization: org }) }}</p>
        <p v-if="errInstance" data-testid="error-reference">{{ t('offb.error.reference', { instance: errInstance }) }}</p>
        <div class="flex justify-end gap-2">
          <button v-if="canRepeat" type="button" data-testid="repeat" class="rounded border border-gray-700 px-3 py-1" @click="startRepeat">{{ t('offb.result.repeat') }}</button>
          <button type="button" data-testid="close" class="rounded border border-gray-700 bg-white px-3 py-1" @click="closeDialog">{{ t('offb.result.close') }}</button>
        </div>
      </div>

      <!-- D2.1 -->
      <form v-else-if="view === 'forcedRequest'" class="space-y-3" @submit.prevent="sendRequest">
        <p>{{ t('offb.forced.request.intro', { organization: org }) }}</p>
        <ChecksTable :checks="attempt?.checks ?? []" only-not-possible />
        <p>{{ t('offb.forced.request.fourEyes') }}</p>
        <p>{{ t('offb.forced.request.notFailed') }}</p>
        <p data-testid="participant-id">{{ t('offb.confirm.participantId', { participantId: participant.id }) }}</p>
        <div>
          <label for="reason" class="block font-medium">{{ t('offb.forced.request.reason.label') }}</label>
          <p id="reason-help" class="text-sm text-gray-700">{{ t('offb.forced.request.reason.help') }}</p>
          <textarea
            id="reason"
            v-model="reason"
            data-testid="reason-input"
            rows="3"
            maxlength="2000"
            class="w-full rounded border border-gray-600 p-2"
            :aria-invalid="showReasonError ? 'true' : undefined"
            :aria-describedby="showReasonError ? 'reason-help reason-error' : 'reason-help'"
            @blur="touched = true"
          ></textarea>
          <p v-if="showReasonError" id="reason-error" data-testid="reason-error" class="text-sm text-red-800">{{ t('offb.forced.request.reason.error') }}</p>
        </div>
        <div class="flex justify-end gap-2">
          <button ref="cancelBtn" type="button" data-testid="cancel" class="rounded border border-gray-700 px-3 py-1" @click="backToStopped">{{ t('offb.confirm.cancel') }}</button>
          <Button type="submit" data-testid="submit" :disabled="!reasonValid || busy" :label="t('offb.forced.request.submit')" class="rounded border border-red-900 bg-red-700 px-3 py-1 text-white disabled:opacity-50" />
        </div>
      </form>

      <!-- D2.2 -->
      <div v-else-if="view === 'forcedSent' && sent" class="space-y-3" data-testid="forced-sent">
        <h3 ref="headingEl" tabindex="-1" aria-live="polite" class="text-base font-bold" data-testid="result-heading">{{ t('offb.forced.pending.heading') }}</h3>
        <p>{{ t('offb.forced.pending.body', { expiresAt: fmt(sent.expiresAt) }) }}</p>
        <p data-testid="forced-reason">{{ t('offb.forced.reason', { reason: sent.reason }) }}</p>
        <p data-testid="reference">{{ t('offb.forced.reference', { requestId: sent.id }) }}</p>
        <div class="flex justify-end"><button type="button" data-testid="close" class="rounded border border-gray-700 px-3 py-1" @click="closeDialog">{{ t('offb.result.close') }}</button></div>
      </div>

      <!-- D2.5 -->
      <div v-else-if="view === 'cancelled'" class="space-y-3" data-testid="forced-cancelled">
        <h3 ref="headingEl" tabindex="-1" aria-live="polite" class="text-base font-bold" data-testid="result-heading">{{ t('offb.forced.cancelled') }}</h3>
        <div class="flex justify-end"><button type="button" data-testid="close" class="rounded border border-gray-700 px-3 py-1" @click="closeDialog">{{ t('offb.result.close') }}</button></div>
      </div>

      <!-- D2.3, D2.4 -->
      <div v-else-if="view === 'review' && request" class="space-y-3" data-testid="review" :data-own="isOwn ? 'true' : 'false'">
        <p>{{ t('offb.forced.review.intro', { requestedBy: request.requestedBy, requestedAt: fmt(request.requestedAt) }) }}</p>
        <p data-testid="forced-reason">{{ t('offb.forced.reason', { reason: request.reason }) }}</p>
        <p data-testid="forced-expires">{{ t('offb.forced.review.expires', { expiresAt: fmt(request.expiresAt) }) }}</p>
        <ChecksTable v-if="reviewChecks.length" :checks="reviewChecks" only-not-possible />
        <template v-if="isOwn">
          <p data-testid="own-request">{{ t('offb.forced.review.ownRequest') }}</p>
        </template>
        <template v-else>
          <p>{{ t('offb.forced.review.effects') }}</p>
          <p class="font-semibold">{{ t('offb.confirm.final') }}</p>
        </template>
        <p data-testid="reference">{{ t('offb.forced.reference', { requestId: request.id }) }}</p>
        <div class="flex flex-wrap justify-end gap-2">
          <button ref="closeBtn" type="button" data-testid="close" class="rounded border border-gray-700 px-3 py-1" @click="closeDialog">{{ t('offb.result.close') }}</button>
          <button type="button" data-testid="cancel-request" :disabled="busy" class="rounded border border-gray-700 px-3 py-1" @click="cancelRequest">{{ t('offb.forced.review.cancelRequest') }}</button>
          <button v-if="!isOwn" type="button" data-testid="confirm-forced" :disabled="busy" class="rounded border border-red-900 bg-red-700 px-3 py-1 text-white" @click="confirmForced">
            {{ t('offb.forced.review.confirm') }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>
