<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import Dialog from 'primevue/dialog'
import Button from 'primevue/button'
import Textarea from 'primevue/textarea'
import ProgressBar from 'primevue/progressbar'
import { ApiError, idp, offb, type Attempt, type ForcedRequest } from '../api'
import { isOperator, login, subject, userName } from '../auth'
import { running } from '../guard'
import { dateTime, t } from '../texts'

/**
 * D1 (off-boarding: confirmation, running, result, error) and D2 (forced off-boarding: request, sent, review, cancelled)
 * as one modal dialog that moves through its states (SCREENS.md, NAVIGATION.md, P1 to P9).
 */
type State =
  | 'confirm' | 'confirmRepeat' | 'running' | 'completed' | 'stopped' | 'interrupted' | 'forced' | 'error'
  | 'forcedRequest' | 'forcedSent' | 'review' | 'reviewOwn' | 'cancelled'
type Ctx = 'offboard' | 'forcedRequest' | 'forcedReview'

const props = defineProps<{
  participant: { id: string; organization: string; status?: string }
  start: 'offboard' | 'repeat' | 'review'
  pending?: ForcedRequest | null
}>()
const emit = defineEmits<{ (e: 'closed', how: { notFound: boolean }): void }>()

const visible = ref(true)
const state = ref<State>('confirm')
const reason = ref('')
const touched = ref(false)
const serverReasonError = ref(false)
const busy = ref(false)
const repeatRun = ref(false)
const attempt = ref<Attempt | null>(null)
const forced = ref<ForcedRequest | null>(props.pending ?? null)
const error = ref<{ key: string; instance?: string; status?: string; unreadable: boolean; noStatus: boolean; ended: boolean; notFound: boolean; titleKey: string }>()
const root = ref<HTMLElement | null>(null)

const org = computed(() => props.participant.organization)
const P = computed(() => ({ organization: org.value, participantId: props.participant.id }))
const reasonValid = computed(() => reason.value.trim().length >= 20 && reason.value.length <= 2000)
const showReasonError = computed(() => (touched.value && !reasonValid.value) || serverReasonError.value)
const checks = computed(() => attempt.value?.checks ?? [])
const anyFailed = computed(() => checks.value.some((c) => c.outcome === 'FAILED'))
const anyNotPossible = computed(() => checks.value.some((c) => c.outcome === 'NOT_POSSIBLE'))
const mayForce = computed(() => anyNotPossible.value && !anyFailed.value && isOperator())

const title = computed(() => {
  switch (state.value) {
    case 'confirm': return t('offb.confirm.title', P.value)
    case 'confirmRepeat': return t('offb.confirmRepeat.title', P.value)
    case 'running': return t('offb.running.title', P.value)
    case 'forcedRequest': return t('offb.forced.request.title', P.value)
    case 'forcedSent': case 'review': case 'reviewOwn': case 'cancelled': return t('offb.forced.review.title', P.value)
    case 'error': return t(error.value?.titleKey ?? 'offb.result.title', P.value)
    default: return t('offb.result.title', P.value)
  }
})
const describedBy = computed(() => {
  if (state.value === 'confirm') return 'd1-intro d1-final'
  if (state.value === 'confirmRepeat') return 'd1-intro d1-final'
  return undefined
})

function focus(sel: string) {
  nextTick(() => setTimeout(() => (document.querySelector(sel) as HTMLElement | null)?.focus(), 80))
}
function enter(s: State) {
  state.value = s
  if (s === 'confirm' || s === 'confirmRepeat' || s === 'forcedRequest') focus('#d-cancel')
  else if (s === 'running') focus('[role="dialog"]')
  else if (s === 'review' || s === 'reviewOwn') focus('#d-close')
  else focus('#d-heading')
}

onMounted(() => {
  if (props.start === 'review') enter(props.pending && props.pending.requestedBy !== subject() ? 'review' : 'reviewOwn')
  else enter(props.start === 'repeat' ? 'confirmRepeat' : 'confirm')
})

function close(notFound = false) {
  if (state.value === 'running') return
  if (error.value?.ended && state.value === 'error') { void login(window.location.pathname + window.location.search); return }
  visible.value = false
  emit('closed', { notFound })
}
function onEscape() {
  if (state.value === 'running') return
  close(error.value?.notFound && state.value === 'error')
}

function show(a: Attempt) {
  attempt.value = a
  const next: Record<string, State> = { COMPLETED: 'completed', STOPPED: 'stopped', INTERRUPTED: 'interrupted', FORCED: 'forced' }
  if (next[a.result]) enter(next[a.result])
  else { void fail(new ApiError(201, null), 'offboard') }
}

async function submit() {
  touched.value = true
  if (!reasonValid.value || busy.value) return
  busy.value = true
  serverReasonError.value = false
  repeatRun.value = state.value === 'confirmRepeat'
  const back = state.value
  enter('running')
  running.active = true
  try {
    show(await offb.offboard(props.participant.id, reason.value))
  } catch (e) {
    await fail(e, 'offboard', back)
  } finally {
    running.active = false
    busy.value = false
  }
}

async function sendForced() {
  touched.value = true
  if (!reasonValid.value || busy.value) return
  busy.value = true
  serverReasonError.value = false
  try {
    forced.value = await offb.requestForced(props.participant.id, reason.value)
    enter('forcedSent')
  } catch (e) {
    await fail(e, 'forcedRequest', 'forcedRequest')
  } finally { busy.value = false }
}

async function confirmForced() {
  if (!forced.value || busy.value) return
  busy.value = true
  repeatRun.value = false
  enter('running')
  running.active = true
  try {
    show(await offb.confirmForced(props.participant.id, forced.value.id))
  } catch (e) {
    await fail(e, 'forcedReview')
  } finally {
    running.active = false
    busy.value = false
  }
}

async function cancelForced() {
  if (!forced.value || busy.value) return
  busy.value = true
  try {
    await offb.cancelForced(props.participant.id, forced.value.id)
    enter('cancelled')
  } catch (e) {
    await fail(e, 'forcedReview')
  } finally { busy.value = false }
}

function toRequest() {
  reason.value = ''
  touched.value = false
  enter('forcedRequest')
}
function toRepeat() {
  reason.value = ''
  touched.value = false
  serverReasonError.value = false
  error.value = undefined
  enter('confirmRepeat')
}

/** D1.7 and the D2 errors (P5): the text by answer and problem type, then the status read again (P6). */
async function fail(e: unknown, ctx: Ctx, back?: State) {
  const err = e instanceof ApiError ? e : new ApiError(0, null, true)
  const kind = err.kind
  const titleKey = ctx === 'forcedRequest' ? 'offb.forced.request.title' : ctx === 'forcedReview' ? 'offb.forced.review.title' : 'offb.result.title'
  let key = 'offb.error.unknown'
  let noStatus = false
  let ended = false
  let notFound = false
  if (err.noAnswer) key = 'offb.error.noAnswer'
  else if (err.status === 400) {
    const aboutReason = /reason/i.test(err.problem?.detail ?? '')
    if (aboutReason && back && (back === 'confirm' || back === 'confirmRepeat' || back === 'forcedRequest')) {
      serverReasonError.value = true
      state.value = back
      focus('#d-reason')
      return
    }
    key = 'offb.error.invalidInput'
  } else if (err.status === 401) { key = 'offb.error.authenticationRequired'; noStatus = true; ended = true }
  else if (err.status === 403) key = 'offb.error.accessDenied'
  else if (err.status === 404) { key = 'offb.error.resourceNotFound'; noStatus = true; notFound = true }
  else if (err.status === 406) key = 'offb.error.notAcceptable'
  else if (err.status === 409 && kind === 'sameOperator') key = 'offb.error.sameOperator'
  else if (err.status === 409 && kind === 'resourceInUse') key = ctx === 'offboard' ? 'offb.error.resourceInUse' : 'offb.error.resourceInUse.forced'
  else if (err.status === 409 && kind === 'invalidState') {
    key = ctx === 'forcedRequest' ? 'offb.error.invalidState.notForceable'
      : ctx === 'forcedReview' ? 'offb.error.invalidState.forcedNotPending' : 'offb.error.invalidState'
  } else if (err.status === 413) key = 'offb.error.payloadTooLarge'
  else if (err.status === 415) key = 'offb.error.unsupportedMediaType'
  else if (err.status === 500) key = 'offb.error.internalError'
  else if (err.status === 503) key = 'offb.error.dependencyUnavailable'

  let status: string | undefined
  let unreadable = false
  if (!noStatus) {
    try {
      const p = await idp.get(props.participant.id)
      status = p.status
      if (key === 'offb.error.invalidState') {
        if (p.status === 'OFFBOARDED') key = 'offb.error.invalidState.offboarded'
        else if (p.isAuthority === true) key = 'offb.error.invalidState.authority'
      }
    } catch { unreadable = true }
  }
  error.value = { key, instance: err.problem?.instance, status, unreadable, noStatus, ended, notFound, titleKey }
  enter('error')
}

const offerRepeatAfterError = computed(() => isOperator() && error.value?.status === 'OFFBOARDING')
const statusLabel = (s?: string) => (s ? t('participants.status.' + s) : '')
const who = (id?: string) => (id && id === subject() ? userName() : id ?? '')
</script>

<template>
  <Dialog
    :visible="visible"
    modal
    :header="title"
    :closable="false"
    :close-on-escape="false"
    :draggable="false"
    :block-scroll="true"
    :pt="{
      mask: { class: 'fixed inset-0 bg-black/40 flex items-center justify-center z-40' },
      root: { class: 'bg-white rounded shadow-xl w-[40rem] max-w-[95vw] max-h-[90vh] overflow-auto p-6 outline-none', tabindex: '-1', 'aria-describedby': describedBy, 'aria-busy': state === 'running' ? 'true' : undefined },
      header: { class: 'mb-4' },
      title: { class: 'text-xl font-semibold' },
    }"
  >
    <div ref="root" @keydown.esc.stop.prevent="onEscape" class="space-y-3 text-sm">
      <!-- D1.1 and D1.2 confirmation (P1) -->
      <template v-if="state === 'confirm' || state === 'confirmRepeat'">
        <template v-if="state === 'confirm'">
          <p id="d1-intro">{{ t('offb.confirm.intro', P) }}</p>
          <p>{{ t('offb.confirm.checks', P) }}</p>
          <p>{{ t('offb.confirm.effects', P) }}</p>
        </template>
        <template v-else>
          <p id="d1-intro">{{ t('offb.confirmRepeat.intro', P) }}</p>
          <p>{{ t('offb.confirmRepeat.effects', P) }}</p>
        </template>
        <p id="d1-final" class="font-semibold">{{ t('offb.confirm.final') }}</p>
        <p class="font-mono">{{ t('offb.confirm.participantId', P) }}</p>
        <div>
          <label for="d-reason" class="block font-medium">{{ t('offb.confirm.reason.label') }}</label>
          <p id="d-reason-help" class="text-slate-600">{{ t('offb.confirm.reason.help') }}</p>
          <Textarea id="d-reason" v-model="reason" rows="4" maxlength="2000" required
            :aria-invalid="showReasonError ? 'true' : undefined"
            :aria-describedby="showReasonError ? 'd-reason-help d-reason-error' : 'd-reason-help'"
            class="mt-1 w-full rounded border border-slate-400 p-2" @blur="touched = true" @input="serverReasonError = false" />
          <p v-if="showReasonError" id="d-reason-error" class="text-red-700">{{ t('offb.confirm.reason.error') }}</p>
        </div>
        <div class="flex justify-end gap-2 pt-2">
          <Button id="d-cancel" autofocus :label="t('offb.confirm.cancel')" class="rounded border border-slate-400 px-3 py-1" @click="close()" />
          <Button :label="t(state === 'confirm' ? 'offb.confirm.submit' : 'offb.confirmRepeat.submit')" :disabled="!reasonValid || busy"
            class="rounded bg-red-700 px-3 py-1 text-white disabled:opacity-50" @click="submit" />
        </div>
      </template>

      <!-- D1.3 running (P4) -->
      <template v-else-if="state === 'running'">
        <div role="status" :aria-label="t('offb.running.aria')">
          <ProgressBar mode="indeterminate" :pt="{ root: { class: 'h-2 w-full overflow-hidden rounded bg-slate-200' }, value: { class: 'h-full w-1/3 bg-slate-700 animate-pulse' } }" />
          <span class="sr-only">{{ t('offb.running.aria') }}</span>
        </div>
        <p>{{ t(repeatRun ? 'offb.running.bodyRepeat' : 'offb.running.body') }}</p>
        <p class="font-semibold">{{ t('offb.running.keepOpen') }}</p>
      </template>

      <!-- D1.4 to D1.6 and D1.8 results (P3) -->
      <template v-else-if="attempt && ['completed', 'stopped', 'interrupted', 'forced'].includes(state)">
        <h3 id="d-heading" tabindex="-1" class="text-lg font-semibold outline-none">
          {{ t({ completed: 'offb.result.completed.heading', stopped: 'offb.result.stopped.heading', interrupted: 'offb.result.interrupted.heading', forced: 'offb.result.forced.heading' }[state as 'completed'], P) }}
        </h3>
        <p>{{ t({ completed: 'offb.result.completed.body', stopped: 'offb.result.stopped.body', interrupted: 'offb.result.interrupted.body', forced: 'offb.result.forced.body' }[state as 'completed'], P) }}</p>
        <template v-if="state === 'forced' && attempt.forcedRequest">
          <p>{{ t('offb.forced.requestedBy', { requestedBy: who(attempt.forcedRequest.requestedBy) }) }}</p>
          <p>{{ t('offb.forced.confirmedBy', { confirmedBy: who(attempt.forcedRequest.confirmedBy) }) }}</p>
          <p class="whitespace-pre-wrap">{{ t('offb.forced.reason', { reason: attempt.forcedRequest.reason }) }}</p>
        </template>
        <p class="font-medium">{{ t('offb.result.statusNow', { status: statusLabel(attempt.participant?.status) }) }}</p>
        <div>
          <h4 class="font-medium">{{ t('offb.result.checks.heading') }}</h4>
          <p v-if="checks.length === 0">{{ t('offb.result.checks.notRun') }}</p>
          <ul v-else class="mt-1 space-y-2">
            <li v-for="c in checks" :key="c.check" :data-outcome="c.outcome" class="rounded border border-slate-200 p-2">
              <span class="font-medium">{{ t('offb.result.check.' + c.check) }}</span>:
              <span :class="{ 'text-red-700 font-semibold': c.outcome === 'FAILED', 'text-amber-700 italic': c.outcome === 'NOT_POSSIBLE' }">
                <span aria-hidden="true">{{ { PASSED: '✓', FAILED: '✗', NOT_POSSIBLE: '?', NOT_APPLICABLE: '○' }[c.outcome] }} </span>{{ t('offb.result.outcome.' + c.outcome, { activeCount: c.activeCount }) }}
              </span>
              <p v-if="c.outcome === 'NOT_POSSIBLE' || c.outcome === 'NOT_APPLICABLE'" class="text-slate-600">
                {{ t('offb.result.outcome.' + c.outcome + '.help.' + c.check) }}
              </p>
            </li>
          </ul>
        </div>
        <template v-if="state === 'stopped'">
          <p v-if="anyFailed">{{ t('offb.result.stopped.next.failed') }}</p>
          <p v-if="anyNotPossible">{{ t('offb.result.stopped.next.notPossible') }}</p>
          <p v-if="mayForce">{{ t('offb.result.stopped.forcedHint') }}</p>
        </template>
        <template v-if="state !== 'stopped'">
          <p>{{ t('offb.result.revokedCredentials', { revokedCredentials: attempt.revokedCredentials }) }}</p>
          <p>{{ t('offb.result.disabledAccounts', { disabledAccounts: attempt.disabledAccounts }) }}</p>
        </template>
        <template v-if="state === 'interrupted'">
          <p v-if="attempt.failedRevocations > 0">{{ t('offb.result.failedRevocations', { failedRevocations: attempt.failedRevocations }) }}</p>
          <p v-if="attempt.failedAccounts > 0">{{ t('offb.result.failedAccounts', { failedAccounts: attempt.failedAccounts }) }}</p>
        </template>
        <p v-if="(state === 'completed' || state === 'forced') && attempt.notification && attempt.notification !== 'NOT_APPLICABLE'">
          {{ t('offb.result.notification.label') }}: {{ t('offb.result.notification.' + attempt.notification) }}
        </p>
        <p class="font-mono text-xs">{{ t('offb.result.reference', { offboardingId: attempt.id }) }}</p>
        <div class="flex justify-end gap-2 pt-2">
          <Button v-if="state === 'stopped' && mayForce" :label="t('offb.result.requestForced')" class="rounded border border-slate-400 px-3 py-1" @click="toRequest" />
          <Button v-if="state === 'interrupted' && isOperator()" :label="t('offb.result.repeat')" class="rounded border border-slate-400 px-3 py-1" @click="toRepeat" />
          <Button :label="t('offb.result.close')" class="rounded bg-slate-800 px-3 py-1 text-white" @click="close()" />
        </div>
      </template>

      <!-- D1.7 and D2 errors (P5) -->
      <template v-else-if="state === 'error' && error">
        <h3 id="d-heading" tabindex="-1" class="text-lg font-semibold outline-none">{{ t('offb.error.heading') }}</h3>
        <p role="alert">{{ t(error.key, P) }}</p>
        <template v-if="!error.noStatus">
          <p v-if="error.unreadable">{{ t('participants.status.unreadable', P) }}</p>
          <p v-else class="font-medium">{{ t('offb.result.statusNow', { status: statusLabel(error.status) }) }}</p>
        </template>
        <p v-if="error.instance" class="font-mono text-xs">{{ t('offb.error.reference', { instance: error.instance }) }}</p>
        <div class="flex justify-end gap-2 pt-2">
          <Button v-if="offerRepeatAfterError" :label="t('offb.result.repeat')" class="rounded border border-slate-400 px-3 py-1" @click="toRepeat" />
          <Button :label="t('offb.result.close')" class="rounded bg-slate-800 px-3 py-1 text-white" @click="close(error.notFound)" />
        </div>
      </template>

      <!-- D2.1 request (P1, P9) -->
      <template v-else-if="state === 'forcedRequest'">
        <p>{{ t('offb.forced.request.intro', P) }}</p>
        <ul class="list-disc pl-5">
          <li v-for="c in checks.filter((x) => x.outcome === 'NOT_POSSIBLE')" :key="c.check">
            {{ t('offb.result.check.' + c.check) }}: {{ t('offb.result.outcome.NOT_POSSIBLE') }}
          </li>
        </ul>
        <p>{{ t('offb.forced.request.fourEyes') }}</p>
        <p>{{ t('offb.forced.request.notFailed') }}</p>
        <p class="font-mono">{{ t('offb.confirm.participantId', P) }}</p>
        <div>
          <label for="d-reason" class="block font-medium">{{ t('offb.forced.request.reason.label') }}</label>
          <p id="d-reason-help" class="text-slate-600">{{ t('offb.forced.request.reason.help') }}</p>
          <Textarea id="d-reason" v-model="reason" rows="4" maxlength="2000" required
            :aria-invalid="showReasonError ? 'true' : undefined"
            :aria-describedby="showReasonError ? 'd-reason-help d-reason-error' : 'd-reason-help'"
            class="mt-1 w-full rounded border border-slate-400 p-2" @blur="touched = true" @input="serverReasonError = false" />
          <p v-if="showReasonError" id="d-reason-error" class="text-red-700">{{ t('offb.forced.request.reason.error') }}</p>
        </div>
        <div class="flex justify-end gap-2 pt-2">
          <Button id="d-cancel" autofocus :label="t('offb.confirm.cancel')" class="rounded border border-slate-400 px-3 py-1" @click="close()" />
          <Button :label="t('offb.forced.request.submit')" :disabled="!reasonValid || busy" class="rounded bg-slate-800 px-3 py-1 text-white disabled:opacity-50" @click="sendForced" />
        </div>
      </template>

      <!-- D2.2 sent, D2.5 cancelled -->
      <template v-else-if="state === 'forcedSent' || state === 'cancelled'">
        <template v-if="state === 'forcedSent' && forced">
          <h3 id="d-heading" tabindex="-1" class="text-lg font-semibold outline-none">{{ t('offb.forced.pending.heading') }}</h3>
          <p>{{ t('offb.forced.pending.body', { expiresAt: dateTime(forced.expiresAt) }) }}</p>
          <p class="whitespace-pre-wrap">{{ t('offb.forced.reason', { reason: forced.reason }) }}</p>
          <p class="font-mono text-xs">{{ t('offb.forced.reference', { requestId: forced.id }) }}</p>
        </template>
        <p v-else id="d-heading" tabindex="-1" class="outline-none">{{ t('offb.forced.cancelled') }}</p>
        <div class="flex justify-end pt-2">
          <Button :label="t('offb.result.close')" class="rounded bg-slate-800 px-3 py-1 text-white" @click="close()" />
        </div>
      </template>

      <!-- D2.3 review by another operator, D2.4 the requester (P9) -->
      <template v-else-if="(state === 'review' || state === 'reviewOwn') && forced">
        <p>{{ t('offb.forced.review.intro', { requestedBy: who(forced.requestedBy), requestedAt: dateTime(forced.requestedAt) }) }}</p>
        <p class="whitespace-pre-wrap">{{ t('offb.forced.reason', { reason: forced.reason }) }}</p>
        <p>{{ t('offb.forced.review.expires', { expiresAt: dateTime(forced.expiresAt) }) }}</p>
        <template v-if="state === 'review'">
          <p>{{ t('offb.forced.review.effects', P) }}</p>
          <p class="font-semibold">{{ t('offb.confirm.final') }}</p>
        </template>
        <p v-else>{{ t('offb.forced.review.ownRequest') }}</p>
        <p class="font-mono text-xs">{{ t('offb.forced.reference', { requestId: forced.id }) }}</p>
        <div class="flex justify-end gap-2 pt-2">
          <Button id="d-close" autofocus :label="t('offb.result.close')" class="rounded border border-slate-400 px-3 py-1" @click="close()" />
          <Button :label="t('offb.forced.review.cancelRequest')" :disabled="busy" class="rounded border border-slate-400 px-3 py-1" @click="cancelForced" />
          <Button v-if="state === 'review'" :label="t('offb.forced.review.confirm')" :disabled="busy" class="rounded bg-red-700 px-3 py-1 text-white disabled:opacity-50" @click="confirmForced" />
        </div>
      </template>
    </div>
  </Dialog>
</template>
