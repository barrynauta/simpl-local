<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, useId, watch } from 'vue'
import ProgressBar from 'primevue/progressbar'
import { t } from '../lib/texts'
import { api, effectiveState, NoAnswerError, type ApiAnswer, type CheckOutcome, type ForcedRequest, type Offboarding, type Participant } from '../lib/api'
import { errorTextKey, type ErrorContext } from '../lib/problems'
import { isValidReason } from '../lib/validation'
import { formatDateTime } from '../lib/format'
import { session } from '../lib/auth'
import { uiState } from '../lib/state'
import CheckList from './CheckList.vue'
import ReasonField from './ReasonField.vue'

// D1 (off-boarding: confirmation, running, result, error) and D2 (forced off-boarding: request, sent,
// review, cancelled) as one modal dialog that moves through its states (SCREENS.md, P1, P3 to P6, P8, P9).

export interface DialogParticipant {
  id: string
  organization: string
  status: string
  isAuthority?: boolean
}

const props = defineProps<{
  participant: DialogParticipant
  start: 'offboard' | 'repeat' | 'review'
  request?: ForcedRequest | null
}>()
const emit = defineEmits<{ closed: [outcome: { changed: boolean; gone: boolean }] }>()

type Phase = 'confirm' | 'running' | 'result' | 'error' | 'forcedRequest' | 'forcedSent' | 'review' | 'cancelled'

interface ErrorView {
  key: string
  instance: string | null
  context: ErrorContext
  statusLine: string | null
  rereadStatus: string | null
  sessionEnded: boolean
  gone: boolean
}

const uid = useId()
const titleId = `dlg-title-${uid}`
const introId = `dlg-intro-${uid}`
const finalId = `dlg-final-${uid}`

const phase = ref<Phase>(props.start === 'review' ? 'review' : 'confirm')
const repeat = ref(props.start === 'repeat')
const reason = ref('')
const forcedReason = ref('')
const submitting = ref(false)
const result = ref<Offboarding | null>(null)
const stoppedResult = ref<Offboarding | null>(null)
const error = ref<ErrorView | null>(null)
const sentRequest = ref<ForcedRequest | null>(null)
const reviewChecks = ref<CheckOutcome[]>([])
const live = ref('')

const dialogEl = ref<HTMLElement | null>(null)
const headingEl = ref<HTMLElement | null>(null)
const cancelBtn = ref<HTMLButtonElement | null>(null)
const closeBtn = ref<HTMLButtonElement | null>(null)

const org = computed(() => props.participant.organization)
const isD2Phase = computed(() => ['forcedSent', 'review', 'cancelled'].includes(phase.value) || (phase.value === 'error' && error.value?.context !== 'offboard'))

const title = computed(() => {
  const organization = org.value
  switch (phase.value) {
    case 'confirm':
      return t(repeat.value ? 'offb.confirmRepeat.title' : 'offb.confirm.title', { organization })
    case 'running':
      return t('offb.running.title', { organization })
    case 'forcedRequest':
      return t('offb.forced.request.title', { organization })
    default:
      return isD2Phase.value ? t('offb.forced.review.title', { organization }) : t('offb.result.title', { organization })
  }
})

const describedBy = computed(() => (phase.value === 'confirm' ? `${introId} ${finalId}` : undefined))

const ownRequest = computed(() => {
  const request = props.request
  if (!request) return false
  const me = session()
  return (!!me.userId && request.requestedBy === me.userId) || (!!me.userName && request.requestedBy === me.userName)
})
const requestPending = computed(() => !!props.request && effectiveState(props.request) === 'PENDING')

// --- result views -------------------------------------------------------------------------------
const hasFailed = computed(() => !!result.value?.checks.some((c) => c.outcome === 'FAILED'))
const hasNotPossible = computed(() => !!result.value?.checks.some((c) => c.outcome === 'NOT_POSSIBLE'))
const forcedAllowed = computed(() => result.value?.result === 'STOPPED' && hasNotPossible.value && !hasFailed.value)
const notPossibleChecks = computed(() => (stoppedResult.value?.checks ?? []).filter((c) => c.outcome === 'NOT_POSSIBLE'))

const resultHeading = computed(() => {
  const r = result.value
  if (!r) return ''
  const organization = org.value
  switch (r.result) {
    case 'COMPLETED':
      return t('offb.result.completed.heading', { organization })
    case 'STOPPED':
      return t('offb.result.stopped.heading')
    case 'INTERRUPTED':
      return t('offb.result.interrupted.heading')
    case 'FORCED':
      return t('offb.result.forced.heading', { organization })
    default:
      return t('offb.error.heading')
  }
})

const statusNow = (status: string) => t('offb.result.statusNow', { status: t(`participants.status.${status}`) })

// --- focus (P8, M20) ------------------------------------------------------------------------------
async function focusForPhase() {
  await nextTick()
  switch (phase.value) {
    case 'confirm':
    case 'forcedRequest':
      cancelBtn.value?.focus()
      break
    case 'running':
      dialogEl.value?.focus()
      break
    case 'review':
      closeBtn.value?.focus()
      break
    default:
      headingEl.value?.focus()
  }
}
watch(phase, (value) => {
  if (value === 'running') live.value = t('offb.running.aria')
  else if (value === 'result') live.value = resultHeading.value
  else if (value === 'error') live.value = t('offb.error.heading')
  void focusForPhase()
})

function focusables(): HTMLElement[] {
  if (!dialogEl.value) return []
  return Array.from(
    dialogEl.value.querySelectorAll<HTMLElement>('button, [href], textarea, input, select, [tabindex]:not([tabindex="-1"])'),
  ).filter((el) => !(el as HTMLButtonElement).disabled && el.offsetParent !== null)
}

function onKeydown(event: KeyboardEvent) {
  if (event.key === 'Escape') {
    event.preventDefault()
    event.stopPropagation()
    if (phase.value === 'running') return
    if (phase.value === 'confirm') cancel()
    else if (phase.value === 'forcedRequest') backToStopped()
    else close()
    return
  }
  if (event.key === 'Tab') {
    const items = focusables()
    if (!items.length) {
      event.preventDefault()
      dialogEl.value?.focus()
      return
    }
    const first = items[0]
    const last = items[items.length - 1]
    const active = document.activeElement
    if (event.shiftKey && (active === first || active === dialogEl.value)) {
      event.preventDefault()
      last.focus()
    } else if (!event.shiftKey && active === last) {
      event.preventDefault()
      first.focus()
    }
  }
}

// keep focus inside while the dialog is open
function onFocusIn(event: FocusEvent) {
  if (dialogEl.value && event.target instanceof Node && !dialogEl.value.contains(event.target)) {
    void focusForPhase()
  }
}

function onBeforeUnload(event: BeforeUnloadEvent) {
  if (uiState.running) {
    event.preventDefault()
    event.returnValue = ''
  }
}

onMounted(() => {
  document.addEventListener('focusin', onFocusIn)
  window.addEventListener('beforeunload', onBeforeUnload)
  if (props.start === 'review') void loadReviewChecks()
  void focusForPhase()
})
onBeforeUnmount(() => {
  document.removeEventListener('focusin', onFocusIn)
  window.removeEventListener('beforeunload', onBeforeUnload)
  uiState.running = false
})

// --- actions ------------------------------------------------------------------------------------
let changed = false

function cancel() {
  emit('closed', { changed, gone: false })
}

function close() {
  if (error.value?.sessionEnded) {
    session().login()
    return
  }
  const gone = !!error.value?.gone
  if (gone) uiState.goneIds.add(props.participant.id)
  emit('closed', { changed: true, gone })
}

function backToStopped() {
  if (stoppedResult.value) {
    result.value = stoppedResult.value
    phase.value = 'result'
  } else {
    close()
  }
}

function toRepeat() {
  repeat.value = true
  reason.value = ''
  error.value = null
  submitting.value = false
  phase.value = 'confirm'
}

function toForcedRequest() {
  stoppedResult.value = result.value
  forcedReason.value = ''
  submitting.value = false
  phase.value = 'forcedRequest'
}

async function rereadStatus(): Promise<{ statusLine: string; status: string | null; isAuthority?: boolean }> {
  try {
    const answer = await api.getParticipant(props.participant.id)
    if (answer.ok && answer.body?.status) {
      return { statusLine: statusNow(answer.body.status), status: answer.body.status, isAuthority: answer.body.isAuthority }
    }
  } catch {
    // shown as unreadable
  }
  return { statusLine: t('participants.status.unreadable', { organization: org.value }), status: null }
}

async function showError(answer: ApiAnswer<unknown> | null, context: ErrorContext) {
  if (answer === null) {
    const reread = await rereadStatus()
    error.value = { key: 'offb.error.noAnswer', instance: null, context, statusLine: reread.statusLine, rereadStatus: reread.status, sessionEnded: false, gone: false }
    phase.value = 'error'
    return
  }
  const type = answer.problemType
  const key0 = errorTextKey(type, answer.status, context)
  if (key0 === 'offb.error.authenticationRequired') {
    error.value = { key: key0, instance: answer.instance, context, statusLine: null, rereadStatus: null, sessionEnded: true, gone: false }
    phase.value = 'error'
    return
  }
  if (key0 === 'offb.error.resourceNotFound' && context === 'offboard') {
    error.value = { key: key0, instance: answer.instance, context, statusLine: null, rereadStatus: null, sessionEnded: false, gone: true }
    phase.value = 'error'
    return
  }
  const reread = await rereadStatus()
  const key = errorTextKey(type, answer.status, context, { status: reread.status ?? undefined, isAuthority: reread.isAuthority })
  error.value = { key, instance: answer.instance, context, statusLine: reread.statusLine, rereadStatus: reread.status, sessionEnded: false, gone: false }
  phase.value = 'error'
}

async function runCall(kind: 'offboard' | 'confirmForced') {
  if (submitting.value) return
  submitting.value = true
  changed = true
  error.value = null
  phase.value = 'running'
  uiState.running = true
  let answer: ApiAnswer<Offboarding> | null = null
  try {
    answer =
      kind === 'offboard'
        ? await api.offboard(props.participant.id, reason.value)
        : await api.confirmForcedRequest(props.participant.id, props.request!.id)
  } catch (failure) {
    if (!(failure instanceof NoAnswerError)) console.error(failure)
    answer = null
  }
  uiState.running = false
  submitting.value = false
  if (answer && answer.status === 201 && answer.body && typeof answer.body === 'object' && 'result' in answer.body) {
    result.value = answer.body
    phase.value = 'result'
    return
  }
  await showError(answer, kind === 'offboard' ? 'offboard' : 'review')
}

async function sendForcedRequest() {
  if (submitting.value || !isValidReason(forcedReason.value)) return
  submitting.value = true
  changed = true
  let answer: ApiAnswer<ForcedRequest> | null = null
  try {
    answer = await api.createForcedRequest(props.participant.id, forcedReason.value)
  } catch {
    answer = null
  }
  submitting.value = false
  if (answer && answer.status === 201 && answer.body) {
    sentRequest.value = answer.body
    phase.value = 'forcedSent'
    return
  }
  await showError(answer, 'request')
}

async function cancelForcedRequest() {
  if (submitting.value || !props.request) return
  submitting.value = true
  changed = true
  let answer: ApiAnswer<ForcedRequest> | null = null
  try {
    answer = await api.cancelForcedRequest(props.participant.id, props.request.id)
  } catch {
    answer = null
  }
  submitting.value = false
  if (answer && answer.ok) {
    phase.value = 'cancelled'
    return
  }
  await showError(answer, 'review')
}

async function loadReviewChecks() {
  const request = props.request
  if (!request?.basedOnOffboardingId) return
  try {
    const answer = await api.getOffboarding(props.participant.id, request.basedOnOffboardingId)
    if (answer.ok && answer.body) reviewChecks.value = answer.body.checks.filter((c) => c.outcome === 'NOT_POSSIBLE')
  } catch {
    reviewChecks.value = []
  }
}

const btn = 'inline-flex items-center rounded border px-3 py-1.5 text-sm font-medium focus:outline-none focus-visible:ring-2 focus-visible:ring-offset-1 focus-visible:ring-blue-700 disabled:cursor-not-allowed disabled:opacity-60'
const secondary = `${btn} border-gray-600 bg-white text-gray-900 hover:bg-gray-100`
const danger = `${btn} border-red-800 bg-red-700 text-white hover:bg-red-800`
</script>

<template>
  <div class="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-2" data-dialog-backdrop>
    <div
      ref="dialogEl"
      role="dialog"
      aria-modal="true"
      :aria-labelledby="titleId"
      :aria-describedby="describedBy"
      :aria-busy="phase === 'running' ? 'true' : undefined"
      tabindex="-1"
      :data-phase="phase"
      class="max-h-[95vh] w-full max-w-2xl overflow-auto rounded bg-white p-6 text-gray-900 shadow-xl focus:outline-none"
      @keydown="onKeydown"
    >
      <h2 :id="titleId" class="text-lg font-bold">{{ title }}</h2>
      <div role="status" aria-live="polite" class="sr-only">{{ live }}</div>

      <!-- D1.1, D1.2 confirmation -->
      <template v-if="phase === 'confirm'">
        <p :id="introId" class="mt-3">{{ repeat ? t('offb.confirmRepeat.intro', { organization: org }) : t('offb.confirm.intro', { organization: org }) }}</p>
        <p v-if="!repeat" class="mt-2">{{ t('offb.confirm.checks') }}</p>
        <p class="mt-2">{{ repeat ? t('offb.confirmRepeat.effects') : t('offb.confirm.effects') }}</p>
        <p :id="finalId" class="mt-2 font-semibold">{{ t('offb.confirm.final') }}</p>
        <p class="mt-2 font-mono text-sm">{{ t('offb.confirm.participantId', { participantId: participant.id }) }}</p>
        <ReasonField
          v-model="reason"
          :id="`reason-${uid}`"
          label-key="offb.confirm.reason.label"
          help-key="offb.confirm.reason.help"
          error-key="offb.confirm.reason.error"
        />
        <div class="mt-5 flex justify-between gap-2">
          <button ref="cancelBtn" type="button" :class="secondary" @click="cancel">{{ t('offb.confirm.cancel') }}</button>
          <button type="button" :class="danger" :disabled="!isValidReason(reason) || submitting" @click="runCall('offboard')">
            {{ repeat ? t('offb.confirmRepeat.submit') : t('offb.confirm.submit') }}
          </button>
        </div>
      </template>

      <!-- D1.3 running -->
      <template v-else-if="phase === 'running'">
        <ProgressBar
          mode="indeterminate"
          :aria-label="t('offb.running.aria')"
          :pt="{ root: { class: 'relative mt-4 h-2 w-full overflow-hidden rounded bg-gray-200' }, value: { class: 'absolute inset-y-0 w-1/3 animate-pulse bg-blue-700' } }"
        />
        <p class="mt-3">{{ (repeat ? t('offb.running.bodyRepeat') : t('offb.running.body')) }}</p>
        <p class="mt-2 font-semibold">{{ t('offb.running.keepOpen') }}</p>
      </template>

      <!-- D1.4 to D1.6, D1.8 results -->
      <template v-else-if="phase === 'result' && result">
        <h3 ref="headingEl" tabindex="-1" class="mt-3 text-base font-bold focus:outline-none" data-result-heading>{{ resultHeading }}</h3>
        <p v-if="result.result === 'COMPLETED'" class="mt-2">{{ t('offb.result.completed.body', { organization: org }) }}</p>
        <p v-else-if="result.result === 'STOPPED'" class="mt-2">{{ t('offb.result.stopped.body', { organization: org }) }}</p>
        <p v-else-if="result.result === 'INTERRUPTED'" class="mt-2">{{ t('offb.result.interrupted.body', { organization: org }) }}</p>
        <template v-else-if="result.result === 'FORCED'">
          <p class="mt-2">{{ t('offb.result.forced.body') }}</p>
          <p v-if="result.forcedRequest" class="mt-2">{{ t('offb.forced.requestedBy', { requestedBy: result.forcedRequest.requestedBy }) }}</p>
          <p v-if="result.forcedRequest">{{ t('offb.forced.confirmedBy', { confirmedBy: result.forcedRequest.confirmedBy }) }}</p>
          <p v-if="result.forcedRequest" class="whitespace-pre-wrap">{{ t('offb.forced.reason', { reason: result.forcedRequest.reason }) }}</p>
        </template>
        <p class="mt-2 font-semibold" data-status-now>{{ statusNow(result.participant.status) }}</p>
        <CheckList :checks="result.checks" />
        <template v-if="result.result === 'STOPPED'">
          <p v-if="hasFailed" class="mt-3">{{ t('offb.result.stopped.next.failed') }}</p>
          <p v-if="hasNotPossible" class="mt-3">{{ t('offb.result.stopped.next.notPossible') }}</p>
          <p v-if="forcedAllowed" class="mt-3">{{ t('offb.result.stopped.forcedHint') }}</p>
        </template>
        <template v-else>
          <p class="mt-3">{{ t('offb.result.revokedCredentials', { revokedCredentials: result.revokedCredentials }) }}</p>
          <p>{{ t('offb.result.disabledAccounts', { disabledAccounts: result.disabledAccounts }) }}</p>
          <template v-if="result.result === 'INTERRUPTED'">
            <p v-if="result.failedRevocations > 0">{{ t('offb.result.failedRevocations', { failedRevocations: result.failedRevocations }) }}</p>
            <p v-if="result.failedAccounts > 0">{{ t('offb.result.failedAccounts', { failedAccounts: result.failedAccounts }) }}</p>
          </template>
          <p v-else-if="['QUEUED', 'SENT', 'NO_ADDRESS'].includes(result.notification)" class="mt-2" data-notification>
            {{ t('offb.result.notification.label') }}: {{ t(`offb.result.notification.${result.notification}`) }}
          </p>
        </template>
        <p class="mt-3 font-mono text-sm">{{ t('offb.result.reference', { offboardingId: result.id }) }}</p>
        <div class="mt-5 flex justify-end gap-2">
          <button v-if="forcedAllowed" type="button" :class="secondary" @click="toForcedRequest">{{ t('offb.result.requestForced') }}</button>
          <button v-if="result.result === 'INTERRUPTED'" type="button" :class="secondary" @click="toRepeat">{{ t('offb.result.repeat') }}</button>
          <button type="button" :class="secondary" @click="close">{{ t('offb.result.close') }}</button>
        </div>
      </template>

      <!-- D1.7 and D2 errors -->
      <template v-else-if="phase === 'error' && error">
        <h3 ref="headingEl" tabindex="-1" class="mt-3 text-base font-bold focus:outline-none" data-error-heading>{{ t('offb.error.heading') }}</h3>
        <p class="mt-2" data-error-text :data-error-key="error.key">{{ t(error.key, { organization: org }) }}</p>
        <p v-if="error.statusLine" class="mt-2 font-semibold" data-status-now>{{ error.statusLine }}</p>
        <p v-if="error.instance" class="mt-2 font-mono text-sm">{{ t('offb.error.reference', { instance: error.instance }) }}</p>
        <div class="mt-5 flex justify-end gap-2">
          <button v-if="error.rereadStatus === 'OFFBOARDING'" type="button" :class="secondary" @click="toRepeat">{{ t('offb.result.repeat') }}</button>
          <button type="button" :class="secondary" @click="close">{{ t('offb.result.close') }}</button>
        </div>
      </template>

      <!-- D2.1 request -->
      <template v-else-if="phase === 'forcedRequest'">
        <p class="mt-3">{{ t('offb.forced.request.intro') }}</p>
        <CheckList :checks="notPossibleChecks" :heading="false" />
        <p class="mt-3">{{ t('offb.forced.request.fourEyes') }}</p>
        <p class="mt-2">{{ t('offb.forced.request.notFailed') }}</p>
        <ReasonField
          v-model="forcedReason"
          :id="`forced-reason-${uid}`"
          label-key="offb.forced.request.reason.label"
          help-key="offb.forced.request.reason.help"
          error-key="offb.forced.request.reason.error"
        />
        <p class="mt-2 font-mono text-sm">{{ t('offb.confirm.participantId', { participantId: participant.id }) }}</p>
        <div class="mt-5 flex justify-between gap-2">
          <button ref="cancelBtn" type="button" :class="secondary" @click="backToStopped">{{ t('offb.confirm.cancel') }}</button>
          <button type="button" :class="danger" :disabled="!isValidReason(forcedReason) || submitting" @click="sendForcedRequest">
            {{ t('offb.forced.request.submit') }}
          </button>
        </div>
      </template>

      <!-- D2.2 request sent -->
      <template v-else-if="phase === 'forcedSent' && sentRequest">
        <h3 ref="headingEl" tabindex="-1" class="mt-3 text-base font-bold focus:outline-none">{{ t('offb.forced.pending.heading') }}</h3>
        <p class="mt-2">{{ t('offb.forced.pending.body', { expiresAt: formatDateTime(sentRequest.expiresAt) }) }}</p>
        <p class="mt-2 whitespace-pre-wrap">{{ t('offb.forced.reason', { reason: sentRequest.reason }) }}</p>
        <p class="mt-2 font-mono text-sm">{{ t('offb.forced.reference', { requestId: sentRequest.id }) }}</p>
        <div class="mt-5 flex justify-end">
          <button type="button" :class="secondary" @click="close">{{ t('offb.result.close') }}</button>
        </div>
      </template>

      <!-- D2.3, D2.4 review -->
      <template v-else-if="phase === 'review' && request">
        <p class="mt-3">{{ t('offb.forced.review.intro', { requestedBy: request.requestedBy, requestedAt: formatDateTime(request.requestedAt) }) }}</p>
        <p class="mt-2 whitespace-pre-wrap">{{ t('offb.forced.reason', { reason: request.reason }) }}</p>
        <CheckList :checks="reviewChecks" :heading="false" v-if="reviewChecks.length" />
        <p class="mt-3">{{ t('offb.forced.review.expires', { expiresAt: formatDateTime(request.expiresAt) }) }}</p>
        <p v-if="!requestPending" class="mt-2 font-semibold" data-request-state="EXPIRED">{{ t('offb.error.invalidState.forcedNotPending') }}</p>
        <p v-else-if="ownRequest" class="mt-2 font-semibold" data-own-request>{{ t('offb.forced.review.ownRequest') }}</p>
        <template v-else>
          <p class="mt-2">{{ t('offb.forced.review.effects') }}</p>
          <p class="mt-2 font-semibold">{{ t('offb.confirm.final') }}</p>
        </template>
        <p class="mt-2 font-mono text-sm">{{ t('offb.forced.reference', { requestId: request.id }) }}</p>
        <div class="mt-5 flex flex-wrap justify-end gap-2">
          <button v-if="requestPending && !ownRequest" type="button" :class="danger" :disabled="submitting" @click="runCall('confirmForced')">
            {{ t('offb.forced.review.confirm') }}
          </button>
          <button v-if="requestPending" type="button" :class="secondary" :disabled="submitting" @click="cancelForcedRequest">
            {{ t('offb.forced.review.cancelRequest') }}
          </button>
          <button ref="closeBtn" type="button" :class="secondary" @click="close">{{ t('offb.result.close') }}</button>
        </div>
      </template>

      <!-- D2.5 cancelled -->
      <template v-else-if="phase === 'cancelled'">
        <p ref="headingEl" tabindex="-1" class="mt-3 font-semibold focus:outline-none">{{ t('offb.forced.cancelled') }}</p>
        <div class="mt-5 flex justify-end">
          <button type="button" :class="secondary" @click="close">{{ t('offb.result.close') }}</button>
        </div>
      </template>
    </div>
  </div>
</template>
