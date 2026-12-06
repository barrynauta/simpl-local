<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import Textarea from 'primevue/textarea'
import ProgressBar from 'primevue/progressbar'
import DialogShell from './DialogShell.vue'
import CheckList from './CheckList.vue'
import { t, fmtDate } from '../texts'
import { btn, btnDanger } from '../ui'
import { running } from '../guard'
import { errorTextKey, type ProblemContext } from '../problem'
import type { ApiResult } from '../api'
import * as api from '../api'
import { NoAnswerError } from '../api'
import type { CheckOutcome, CloseInfo, ForcedRequest, Offboarding } from '../types'

type Phase = 'confirm' | 'running' | 'result' | 'error' | 'forcedRequest' | 'forcedSent' | 'review' | 'cancelled'
interface ErrInfo {
  textKey: string
  instance?: string
  /** The participant as read again; null when it could not be read. */
  reread: { status?: string; isAuthority?: boolean } | null
  showStatus: boolean
  gone: boolean
  login: boolean
}

const props = defineProps<{
  participant: { id: string; organization: string }
  mode: 'confirm' | 'repeat' | 'review'
  request?: ForcedRequest | null
  me?: string
  /** The user name, in case the request records it instead of the user id. */
  meAlt?: string
}>()
const emit = defineEmits<{ (e: 'close', info: CloseInfo): void }>()

const org = props.participant.organization
const shell = ref<InstanceType<typeof DialogShell> | null>(null)
const phase = ref<Phase>(props.mode === 'review' ? 'review' : 'confirm')
const isRepeat = ref(props.mode === 'repeat')
const reason = ref('')
const touched = ref(false)
const busy = ref(false)
const result = ref<Offboarding | null>(null)
const err = ref<ErrInfo | null>(null)
const sent = ref<ForcedRequest | null>(null)
const req = ref<ForcedRequest | null>(props.request ?? null)
const reviewChecks = ref<CheckOutcome[]>([])
const runningRepeat = ref(false)
const announce = ref('')

const reasonValid = computed(() => reason.value.trim().length >= 20 && reason.value.length <= 2000)
const showReasonError = computed(() => touched.value && !reasonValid.value)
const ownRequest = computed(
  () => !!req.value && [props.me, props.meAlt].some((x) => !!x && x === req.value!.requestedBy),
)

const stoppedNotPossibleOnly = computed(() => {
  const r = result.value
  if (!r || r.result !== 'STOPPED') return false
  return r.checks.some((c) => c.outcome === 'NOT_POSSIBLE') && !r.checks.some((c) => c.outcome === 'FAILED')
})

const titleKey = computed(() => {
  switch (phase.value) {
    case 'confirm':
      return isRepeat.value ? 'offb.confirmRepeat.title' : 'offb.confirm.title'
    case 'running':
      return 'offb.running.title'
    case 'forcedRequest':
      return 'offb.forced.request.title'
    case 'review':
    case 'forcedSent':
    case 'cancelled':
      return 'offb.forced.review.title'
    default:
      return 'offb.result.title'
  }
})
const title = computed(() => t(titleKey.value, { organization: org }))
const describedby = computed(() =>
  phase.value === 'confirm' ? 'dlg-intro dlg-final' : phase.value === 'review' && !ownRequest.value ? 'dlg-effects dlg-final' : undefined,
)

watch(phase, async (p) => {
  running.value = p === 'running'
  await nextTick()
  shell.value?.focusInitial()
})

onMounted(async () => {
  await nextTick()
  shell.value?.focusInitial()
  if (props.mode === 'review' && req.value) {
    try {
      const r = await api.getOffboarding(props.participant.id, req.value.basedOnOffboardingId)
      if (r.status === 200 && r.body) {
        reviewChecks.value = (r.body.checks ?? []).filter((c: CheckOutcome) => c.outcome === 'NOT_POSSIBLE')
      }
    } catch {
      /* the list of checks stays empty */
    }
  }
})
onBeforeUnmount(() => {
  running.value = false
})

function close(info: Partial<CloseInfo> = {}) {
  emit('close', { reload: true, gone: false, login: false, ...info })
}

function onEscape() {
  if (phase.value === 'running') return
  if (phase.value === 'confirm') return close({ reload: false })
  if (phase.value === 'forcedRequest') return backToStopped()
  if (phase.value === 'review') return close({ reload: false })
  return closeFromResult()
}

function closeFromResult() {
  close({ gone: err.value?.gone ?? false, login: err.value?.login ?? false })
}

function backToStopped() {
  phase.value = 'result'
}

async function reread(): Promise<ErrInfo['reread']> {
  try {
    const r = await api.getParticipant(props.participant.id)
    return r.status === 200 && r.body ? { status: r.body.status, isAuthority: r.body.isAuthority } : null
  } catch {
    return null
  }
}

async function fail(status: number, type: unknown, instance: string | undefined, ctx: ProblemContext, noAnswer = false) {
  const gone = !noAnswer && status === 404
  const loginNeeded = !noAnswer && status === 401
  const info: ErrInfo = {
    textKey: 'offb.error.noAnswer',
    instance,
    reread: null,
    showStatus: !gone && !loginNeeded,
    gone,
    login: loginNeeded,
  }
  if (!gone && !loginNeeded) info.reread = await reread()
  if (!noAnswer) info.textKey = errorTextKey(status, type, ctx, info.reread)
  err.value = info
  busy.value = false
  announce.value = t('offb.error.heading')
  phase.value = 'error'
}

async function handle(call: () => Promise<ApiResult>, ctx: ProblemContext) {
  let res: ApiResult
  try {
    res = await call()
  } catch (e) {
    if (e instanceof NoAnswerError) return fail(0, null, undefined, ctx, true)
    return fail(0, null, undefined, ctx, true)
  }
  if (res.status === 201 && res.body && typeof res.body === 'object' && (res.body as any).result) {
    result.value = res.body as Offboarding
    busy.value = false
    announce.value = headingText.value
    phase.value = 'result'
    return
  }
  await fail(res.status, res.problem?.type, (res.problem as any)?.instance, ctx)
}

function startOffboard() {
  if (!reasonValid.value || busy.value) return
  busy.value = true
  runningRepeat.value = isRepeat.value
  phase.value = 'running'
  void handle(() => api.offboardParticipant(props.participant.id, reason.value), 'offboard')
}

function confirmForced() {
  if (busy.value || !req.value) return
  busy.value = true
  runningRepeat.value = false
  const id = req.value.id
  phase.value = 'running'
  void handle(() => api.confirmForcedOffboardingRequest(props.participant.id, id), 'forcedDecide')
}

async function cancelForced() {
  if (busy.value || !req.value) return
  busy.value = true
  try {
    const res = await api.cancelForcedOffboardingRequest(props.participant.id, req.value.id)
    if (res.status === 200) {
      busy.value = false
      phase.value = 'cancelled'
      return
    }
    await fail(res.status, res.problem?.type, (res.problem as any)?.instance, 'forcedDecide')
  } catch {
    await fail(0, null, undefined, 'forcedDecide', true)
  }
}

function openForcedRequest() {
  reason.value = ''
  touched.value = false
  phase.value = 'forcedRequest'
}

async function sendForced() {
  if (!reasonValid.value || busy.value) return
  busy.value = true
  try {
    const res = await api.createForcedOffboardingRequest(props.participant.id, reason.value)
    if (res.status === 201 && res.body) {
      sent.value = res.body as ForcedRequest
      busy.value = false
      phase.value = 'forcedSent'
      return
    }
    await fail(res.status, res.problem?.type, (res.problem as any)?.instance, 'forcedCreate')
  } catch {
    await fail(0, null, undefined, 'forcedCreate', true)
  }
}

function openRepeat() {
  isRepeat.value = true
  reason.value = ''
  touched.value = false
  busy.value = false
  phase.value = 'confirm'
}

const resultKind = computed(() => result.value?.result)
const headingText = computed(() => {
  switch (resultKind.value) {
    case 'COMPLETED':
      return t('offb.result.completed.heading', { organization: org })
    case 'FORCED':
      return t('offb.result.forced.heading', { organization: org })
    case 'STOPPED':
      return t('offb.result.stopped.heading')
    case 'INTERRUPTED':
      return t('offb.result.interrupted.heading')
    default:
      return ''
  }
})
const bodyText = computed(() => {
  switch (resultKind.value) {
    case 'COMPLETED':
      return t('offb.result.completed.body', { organization: org })
    case 'FORCED':
      return t('offb.result.forced.body')
    case 'STOPPED':
      return t('offb.result.stopped.body', { organization: org })
    case 'INTERRUPTED':
      return t('offb.result.interrupted.body', { organization: org })
    default:
      return ''
  }
})
const stoppedFailed = computed(() => !!result.value?.checks.some((c) => c.outcome === 'FAILED'))
const stoppedNotPossible = computed(() => !!result.value?.checks.some((c) => c.outcome === 'NOT_POSSIBLE'))
const statusNow = computed(() => (result.value ? t('participants.status.' + result.value.participant.status) : ''))
const errStatusLine = computed(() => {
  const e = err.value
  if (!e || !e.showStatus) return null
  if (e.reread?.status) return t('offb.result.statusNow', { status: t('participants.status.' + e.reread.status) })
  return t('participants.status.unreadable', { organization: org })
})
const errRepeat = computed(() => err.value?.reread?.status === 'OFFBOARDING')

defineExpose({ phase })
</script>

<template>
  <DialogShell ref="shell" :labelledby="'dlg-title'" :describedby="describedby" @escape="onEscape">
    <h2 id="dlg-title" class="mb-3 text-lg font-bold" data-testid="dialog-title">{{ title }}</h2>
    <div class="sr-only" role="status" aria-live="polite" data-testid="announcer">{{ announce }}</div>

    <!-- D1.1 and D1.2 confirmation -->
    <form v-if="phase === 'confirm'" data-testid="confirm-panel" @submit.prevent="startOffboard">
      <p id="dlg-intro">{{ isRepeat ? t('offb.confirmRepeat.intro', { organization: org }) : t('offb.confirm.intro', { organization: org }) }}</p>
      <p v-if="!isRepeat" class="mt-2">{{ t('offb.confirm.checks') }}</p>
      <p class="mt-2">{{ isRepeat ? t('offb.confirmRepeat.effects') : t('offb.confirm.effects') }}</p>
      <p id="dlg-final" class="mt-2 font-semibold">{{ t('offb.confirm.final') }}</p>
      <p class="mt-2" data-testid="participant-id">{{ t('offb.confirm.participantId', { participantId: participant.id }) }}</p>
      <label for="reason" class="mt-3 block font-medium">{{ t('offb.confirm.reason.label') }}</label>
      <p id="reason-help" class="text-sm text-slate-700">{{ t('offb.confirm.reason.help') }}</p>
      <Textarea
        id="reason"
        v-model="reason"
        data-testid="reason-input"
        rows="4"
        maxlength="2000"
        class="mt-1 w-full rounded border border-slate-500 p-2"
        :aria-invalid="showReasonError ? 'true' : undefined"
        :aria-describedby="showReasonError ? 'reason-help reason-error' : 'reason-help'"
        @blur="touched = true"
      />
      <p v-if="showReasonError" id="reason-error" data-testid="reason-error" class="text-sm text-red-800">{{ t('offb.confirm.reason.error') }}</p>
      <div class="mt-4 flex justify-end gap-2">
        <button type="button" data-testid="dialog-cancel" data-autofocus :class="btn" @click="close({ reload: false })">{{ t('offb.confirm.cancel') }}</button>
        <button
          type="submit"
          data-testid="dialog-submit"
          :class="btnDanger"
          :disabled="!reasonValid || busy"
        >
          {{ isRepeat ? t('offb.confirmRepeat.submit') : t('offb.confirm.submit') }}
        </button>
      </div>
    </form>

    <!-- D1.3 running -->
    <div v-else-if="phase === 'running'" data-testid="running-panel">
      <div role="status" data-testid="running-status">{{ t('offb.running.aria') }}</div>
      <ProgressBar mode="indeterminate" :aria-label="t('offb.running.aria')" class="my-3 h-2 w-full overflow-hidden rounded bg-slate-200" />
      <p>{{ runningRepeat ? t('offb.running.bodyRepeat') : t('offb.running.body') }}</p>
      <p class="mt-2 font-medium">{{ t('offb.running.keepOpen') }}</p>
    </div>

    <!-- D1.4 to D1.6, D1.8 results -->
    <div v-else-if="phase === 'result' && result" data-testid="result-panel" :data-result="result.result">
      <h3 tabindex="-1" data-autofocus data-testid="result-heading" class="text-base font-semibold">{{ headingText }}</h3>
      <p class="mt-2" data-testid="result-body">{{ bodyText }}</p>
      <template v-if="result.result === 'FORCED' && result.forcedRequest">
        <p data-testid="forced-requested-by">{{ t('offb.forced.requestedBy', { requestedBy: result.forcedRequest.requestedBy }) }}</p>
        <p data-testid="forced-confirmed-by">{{ t('offb.forced.confirmedBy', { confirmedBy: result.forcedRequest.confirmedBy }) }}</p>
        <p data-testid="forced-reason">{{ t('offb.forced.reason', { reason: result.forcedRequest.reason }) }}</p>
      </template>
      <p class="mt-2" data-testid="status-now">{{ t('offb.result.statusNow', { status: statusNow }) }}</p>
      <CheckList :checks="result.checks" />
      <template v-if="result.result === 'STOPPED'">
        <p v-if="stoppedFailed" class="mt-2" data-testid="next-failed">{{ t('offb.result.stopped.next.failed') }}</p>
        <p v-if="stoppedNotPossible" class="mt-2" data-testid="next-not-possible">{{ t('offb.result.stopped.next.notPossible') }}</p>
        <p v-if="stoppedNotPossibleOnly" class="mt-2" data-testid="forced-hint">{{ t('offb.result.stopped.forcedHint') }}</p>
      </template>
      <template v-if="result.result !== 'STOPPED'">
        <p class="mt-2" data-testid="revoked-credentials">{{ t('offb.result.revokedCredentials', { revokedCredentials: result.revokedCredentials }) }}</p>
        <p data-testid="disabled-accounts">{{ t('offb.result.disabledAccounts', { disabledAccounts: result.disabledAccounts }) }}</p>
      </template>
      <template v-if="result.result === 'INTERRUPTED'">
        <p v-if="result.failedRevocations > 0" data-testid="failed-revocations">{{ t('offb.result.failedRevocations', { failedRevocations: result.failedRevocations }) }}</p>
        <p v-if="result.failedAccounts > 0" data-testid="failed-accounts">{{ t('offb.result.failedAccounts', { failedAccounts: result.failedAccounts }) }}</p>
      </template>
      <p v-if="result.result === 'COMPLETED' || result.result === 'FORCED'" class="mt-2" data-testid="notification">
        <span>{{ t('offb.result.notification.label') }}</span>:
        <span data-testid="notification-state" :data-state="result.notification">{{ t('offb.result.notification.' + result.notification) }}</span>
      </p>
      <p class="mt-2 text-sm" data-testid="reference">{{ t('offb.result.reference', { offboardingId: result.id }) }}</p>
      <div class="mt-4 flex justify-end gap-2">
        <button v-if="result.result === 'STOPPED' && stoppedNotPossibleOnly" type="button" data-testid="request-forced" :class="btn" @click="openForcedRequest">{{ t('offb.result.requestForced') }}</button>
        <button v-if="result.result === 'INTERRUPTED'" type="button" data-testid="result-repeat" :class="btn" @click="openRepeat">{{ t('offb.result.repeat') }}</button>
        <button type="button" data-testid="result-close" :class="btn" @click="closeFromResult">{{ t('offb.result.close') }}</button>
      </div>
    </div>

    <!-- D1.7 error -->
    <div v-else-if="phase === 'error' && err" data-testid="error-panel">
      <h3 tabindex="-1" data-autofocus data-testid="error-heading" class="text-base font-semibold">{{ t('offb.error.heading') }}</h3>
      <p class="mt-2" role="alert" data-testid="problem-message" :data-text-key="err.textKey">{{ t(err.textKey, { organization: org }) }}</p>
      <p v-if="errStatusLine" class="mt-2" data-testid="status-now">{{ errStatusLine }}</p>
      <p v-if="err.instance" class="mt-2 text-sm" data-testid="error-reference">{{ t('offb.error.reference', { instance: err.instance }) }}</p>
      <div class="mt-4 flex justify-end gap-2">
        <button v-if="errRepeat" type="button" data-testid="result-repeat" :class="btn" @click="openRepeat">{{ t('offb.result.repeat') }}</button>
        <button type="button" data-testid="result-close" :class="btn" @click="closeFromResult">{{ t('offb.result.close') }}</button>
      </div>
    </div>

    <!-- D2.1 request -->
    <form v-else-if="phase === 'forcedRequest'" data-testid="forced-request-panel" @submit.prevent="sendForced">
      <p>{{ t('offb.forced.request.intro') }}</p>
      <CheckList v-if="result" :checks="result.checks.filter((c) => c.outcome === 'NOT_POSSIBLE')" hide-when-empty />
      <p class="mt-2">{{ t('offb.forced.request.fourEyes') }}</p>
      <p class="mt-2">{{ t('offb.forced.request.notFailed') }}</p>
      <p class="mt-2" data-testid="participant-id">{{ t('offb.confirm.participantId', { participantId: participant.id }) }}</p>
      <label for="reason" class="mt-3 block font-medium">{{ t('offb.forced.request.reason.label') }}</label>
      <p id="reason-help" class="text-sm text-slate-700">{{ t('offb.forced.request.reason.help') }}</p>
      <Textarea
        id="reason"
        v-model="reason"
        data-testid="reason-input"
        rows="4"
        maxlength="2000"
        class="mt-1 w-full rounded border border-slate-500 p-2"
        :aria-invalid="showReasonError ? 'true' : undefined"
        :aria-describedby="showReasonError ? 'reason-help reason-error' : 'reason-help'"
        @blur="touched = true"
      />
      <p v-if="showReasonError" id="reason-error" data-testid="reason-error" class="text-sm text-red-800">{{ t('offb.forced.request.reason.error') }}</p>
      <div class="mt-4 flex justify-end gap-2">
        <button type="button" data-testid="dialog-cancel" data-autofocus :class="btn" @click="backToStopped">{{ t('offb.confirm.cancel') }}</button>
        <button type="submit" data-testid="forced-send" :class="btnDanger" :disabled="!reasonValid || busy">{{ t('offb.forced.request.submit') }}</button>
      </div>
    </form>

    <!-- D2.2 sent -->
    <div v-else-if="phase === 'forcedSent' && sent" data-testid="forced-sent-panel">
      <h3 tabindex="-1" data-autofocus data-testid="result-heading" class="text-base font-semibold">{{ t('offb.forced.pending.heading') }}</h3>
      <p class="mt-2" data-testid="forced-pending-body">{{ t('offb.forced.pending.body', { expiresAt: fmtDate(sent.expiresAt) }) }}</p>
      <p class="mt-2" data-testid="forced-reason">{{ t('offb.forced.reason', { reason: sent.reason }) }}</p>
      <p class="mt-2 text-sm" data-testid="reference">{{ t('offb.forced.reference', { requestId: sent.id }) }}</p>
      <div class="mt-4 flex justify-end"><button type="button" data-testid="result-close" :class="btn" @click="close()">{{ t('offb.result.close') }}</button></div>
    </div>

    <!-- D2.3 and D2.4 review -->
    <div v-else-if="phase === 'review' && req" data-testid="review-panel" :data-own="ownRequest ? 'true' : 'false'">
      <p data-testid="review-intro">{{ t('offb.forced.review.intro', { requestedBy: req.requestedBy, requestedAt: fmtDate(req.requestedAt) }) }}</p>
      <p class="mt-2" data-testid="forced-reason">{{ t('offb.forced.reason', { reason: req.reason }) }}</p>
      <p class="mt-2" data-testid="review-expires">{{ t('offb.forced.review.expires', { expiresAt: fmtDate(req.expiresAt) }) }}</p>
      <CheckList :checks="reviewChecks" hide-when-empty />
      <p v-if="ownRequest" class="mt-2" data-testid="own-request">{{ t('offb.forced.review.ownRequest') }}</p>
      <p v-else id="dlg-effects" class="mt-2">{{ t('offb.forced.review.effects') }}</p>
      <p v-if="!ownRequest" id="dlg-final" class="mt-2 font-semibold">{{ t('offb.confirm.final') }}</p>
      <p class="mt-2 text-sm" data-testid="reference">{{ t('offb.forced.reference', { requestId: req.id }) }}</p>
      <div class="mt-4 flex flex-wrap justify-end gap-2">
        <button type="button" data-testid="result-close" data-autofocus :class="btn" @click="close({ reload: false })">{{ t('offb.result.close') }}</button>
        <button type="button" data-testid="forced-cancel-request" :class="btn" :disabled="busy" @click="cancelForced">{{ t('offb.forced.review.cancelRequest') }}</button>
        <button v-if="!ownRequest" type="button" data-testid="forced-confirm" :class="btnDanger" :disabled="busy" @click="confirmForced">{{ t('offb.forced.review.confirm') }}</button>
      </div>
    </div>

    <!-- D2.5 cancelled -->
    <div v-else-if="phase === 'cancelled'" data-testid="cancelled-panel">
      <h3 tabindex="-1" data-autofocus data-testid="result-heading" class="text-base font-semibold">{{ t('offb.forced.cancelled') }}</h3>
      <div class="mt-4 flex justify-end"><button type="button" data-testid="result-close" :class="btn" @click="close()">{{ t('offb.result.close') }}</button></div>
    </div>
  </DialogShell>
</template>
