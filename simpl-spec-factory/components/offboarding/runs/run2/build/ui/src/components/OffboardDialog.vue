<script setup lang="ts">
/**
 * D1 (off-boarding: confirmation, running, result, error) and D2 (forced off-boarding: request, sent, review,
 * cancelled) as one modal dialog that moves through its states (SCREENS.md, PATTERNS P1 to P9).
 */
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import Button from 'primevue/button'
import { t } from '../lib/texts'
import { session } from '../lib/auth'
import {
  type Attempt, type Check, type ForcedRequest, type Participant, cancelForced, confirmForced, formatDateTime,
  getParticipant, offboard, requestForced, validReason,
} from '../lib/api'
import { errorKey, reasonRefused, type Operation } from '../lib/problems'
import { running } from '../lib/running'

type State = 'confirm' | 'confirmRepeat' | 'running' | 'result' | 'error' | 'forcedRequest' | 'forcedSent'
  | 'review' | 'cancelled'

const props = defineProps<{
  participant: Participant
  mode: 'offboard' | 'repeat' | 'review'
  pending?: ForcedRequest | null
}>()
const emit = defineEmits<{ (e: 'close', removed: boolean): void }>()

const state = ref<State>(props.mode === 'review' ? 'review' : props.mode === 'repeat' ? 'confirmRepeat' : 'confirm')
const reason = ref('')
const reasonTouched = ref(false)
const reasonServerError = ref(false)
const sending = ref(false)
const attempt = ref<Attempt | null>(null)
const forced = ref<ForcedRequest | null>(props.pending ?? null)
const lastStopped = ref<Attempt | null>(null)
const error = ref<{ key: string; instance?: string; status: number | null } | null>(null)
const reRead = ref<Participant | null>(null)
const reReadFailed = ref(false)
const repeatRun = ref(false)
const removed = ref(false)

const dialog = ref<HTMLElement | null>(null)
const firstFocus = ref<HTMLElement | null>(null)
const heading = ref<HTMLElement | null>(null)

const org = computed(() => props.participant.organization)
const pid = computed(() => props.participant.id)
const reasonOk = computed(() => validReason(reason.value))
const showReasonError = computed(() => (reasonTouched.value && !reasonOk.value) || reasonServerError.value)
const ownRequest = computed(() => !!forced.value && forced.value.requestedBy === session.userId)

const title = computed(() => {
  switch (state.value) {
    case 'confirm': return t('offb.confirm.title', { organization: org.value })
    case 'confirmRepeat': return t('offb.confirmRepeat.title', { organization: org.value })
    case 'running': return t('offb.running.title', { organization: org.value })
    case 'forcedRequest': return t('offb.forced.request.title', { organization: org.value })
    case 'forcedSent': case 'review': case 'cancelled':
      return t('offb.forced.review.title', { organization: org.value })
    default: return t('offb.result.title', { organization: org.value })
  }
})

function statusText(status?: string): string {
  return status ? t(`participants.status.${status}`) : ''
}

function outcomeText(c: Check): string {
  return t(`offb.result.outcome.${c.outcome}`, { activeCount: c.activeCount })
}

function outcomeHelp(c: Check): string | null {
  if (c.outcome === 'NOT_POSSIBLE' || c.outcome === 'NOT_APPLICABLE') {
    return t(`offb.result.outcome.${c.outcome}.help.${c.check}`)
  }
  return null
}

const MARK: Record<string, string> = { PASSED: '✓', FAILED: '✗', NOT_POSSIBLE: '?', NOT_APPLICABLE: '-' }

const anyFailed = computed(() => attempt.value?.checks.some((c) => c.outcome === 'FAILED') ?? false)
const anyNotPossible = computed(() => attempt.value?.checks.some((c) => c.outcome === 'NOT_POSSIBLE') ?? false)
const forceable = computed(() => attempt.value?.result === 'STOPPED' && anyNotPossible.value && !anyFailed.value)

async function focus(target: 'first' | 'dialog' | 'heading') {
  await nextTick()
  const el = target === 'first' ? firstFocus.value : target === 'heading' ? heading.value : dialog.value
  ;(el ?? dialog.value)?.focus()
}

async function readAgain(): Promise<void> {
  const a = await getParticipant(pid.value)
  if (a.status === 200 && a.body) {
    reRead.value = a.body
    reReadFailed.value = false
  } else {
    reRead.value = null
    reReadFailed.value = a.status !== 404
    if (a.status === 404) removed.value = true
  }
}

async function showError(op: Operation, status: number | null, problem: Parameters<typeof errorKey>[2]) {
  const authEnded = status === 401 && problem?.slug === 'authenticationRequired'
  if (!authEnded && !(status === 404 && problem?.slug === 'resourceNotFound')) {
    await readAgain()
  } else if (status === 404) {
    removed.value = true
  }
  error.value = {
    key: errorKey(op, status, problem, reRead.value ? { status: reRead.value.status, isAuthority: reRead.value.isAuthority } : null),
    instance: problem?.instance,
    status,
  }
  state.value = 'error'
  await focus('heading')
}

function begin(): boolean {
  if (sending.value) return false
  sending.value = true
  running.value = true
  state.value = 'running'
  void focus('dialog')
  return true
}

function end() {
  sending.value = false
  running.value = false
}

async function submitOffboard() {
  reasonTouched.value = true
  if (!reasonOk.value || sending.value) return
  repeatRun.value = state.value === 'confirmRepeat'
  const back = state.value
  if (!begin()) return
  reasonServerError.value = false
  const a = await offboard(pid.value, reason.value)
  end()
  if (a.status === 201 && a.body) {
    attempt.value = a.body
    if (a.body.result === 'STOPPED') lastStopped.value = a.body
    state.value = 'result'
    await focus('heading')
  } else if (reasonRefused(a.status, a.problem)) {
    reasonServerError.value = true
    state.value = back
    await focus('first')
  } else {
    await showError('offboard', a.status, a.problem)
  }
}

function toForcedRequest() {
  reason.value = ''
  reasonTouched.value = false
  reasonServerError.value = false
  state.value = 'forcedRequest'
  void focus('first')
}

function toRepeat() {
  reason.value = ''
  reasonTouched.value = false
  reasonServerError.value = false
  state.value = 'confirmRepeat'
  void focus('first')
}

async function submitForcedRequest() {
  reasonTouched.value = true
  if (!reasonOk.value || sending.value) return
  sending.value = true
  const a = await requestForced(pid.value, reason.value)
  sending.value = false
  if (a.status === 201 && a.body) {
    forced.value = a.body
    state.value = 'forcedSent'
    await focus('heading')
  } else if (reasonRefused(a.status, a.problem)) {
    reasonServerError.value = true
    await focus('first')
  } else {
    await showError('forcedRequest', a.status, a.problem)
  }
}

async function submitConfirm() {
  if (!forced.value || !begin()) return
  const a = await confirmForced(pid.value, forced.value.id)
  end()
  if (a.status === 201 && a.body) {
    attempt.value = a.body
    state.value = 'result'
    await focus('heading')
  } else {
    await showError('forcedConfirm', a.status, a.problem)
  }
}

async function submitCancel() {
  if (!forced.value || sending.value) return
  sending.value = true
  const a = await cancelForced(pid.value, forced.value.id)
  sending.value = false
  if (a.status === 200) {
    state.value = 'cancelled'
    await focus('heading')
  } else {
    await showError('forcedCancel', a.status, a.problem)
  }
}

function close() {
  if (state.value === 'running') return
  emit('close', removed.value)
}

function onKey(e: KeyboardEvent) {
  if (e.key === 'Escape') {
    e.preventDefault()
    close()
  } else if (e.key === 'Tab' && dialog.value) {
    const items = [...dialog.value.querySelectorAll<HTMLElement>('button:not([disabled]), textarea, [href]')]
    if (items.length === 0) { e.preventDefault(); return }
    const first = items[0]
    const last = items[items.length - 1]
    if (e.shiftKey && document.activeElement === first) { e.preventDefault(); last.focus() }
    else if (!e.shiftKey && document.activeElement === last) { e.preventDefault(); first.focus() }
  }
}

onMounted(() => focus('first'))
onBeforeUnmount(() => { running.value = false })

const describedBy = computed(() => {
  if (state.value === 'confirm') return 'd1-intro d1-final'
  if (state.value === 'confirmRepeat') return 'd1-intro d1-final'
  return undefined
})
const statusNow = computed(() => (attempt.value ? statusText(attempt.value.participant.status) : ''))
</script>

<template>
  <div class="fixed inset-0 z-40 flex items-center justify-center bg-black/40" @mousedown.self="state !== 'running' && false">
    <div ref="dialog" role="dialog" aria-modal="true" :aria-labelledby="'d1-title'" :aria-describedby="describedBy"
         tabindex="-1" class="max-h-[90vh] w-full max-w-2xl overflow-y-auto rounded bg-white p-6 shadow-xl outline-none"
         data-testid="offboard-dialog" :data-state="state" @keydown="onKey">
      <h2 id="d1-title" class="mb-4 text-xl font-semibold">{{ title }}</h2>

      <!-- D1.1 and D1.2 confirmation -->
      <template v-if="state === 'confirm' || state === 'confirmRepeat'">
        <template v-if="state === 'confirm'">
          <p id="d1-intro" class="mb-2">{{ t('offb.confirm.intro', { organization: org }) }}</p>
          <p class="mb-2">{{ t('offb.confirm.checks', { organization: org }) }}</p>
          <p class="mb-2">{{ t('offb.confirm.effects', { organization: org }) }}</p>
        </template>
        <template v-else>
          <p id="d1-intro" class="mb-2">{{ t('offb.confirmRepeat.intro', { organization: org }) }}</p>
          <p class="mb-2">{{ t('offb.confirmRepeat.effects', { organization: org }) }}</p>
        </template>
        <p id="d1-final" class="mb-2 font-semibold">{{ t('offb.confirm.final', { organization: org }) }}</p>
        <p class="mb-4 font-mono text-sm">{{ t('offb.confirm.participantId', { participantId: pid }) }}</p>
        <label for="d1-reason" class="block font-medium">{{ t('offb.confirm.reason.label') }}</label>
        <p id="d1-reason-help" class="text-sm text-gray-600">{{ t('offb.confirm.reason.help') }}</p>
        <textarea id="d1-reason" v-model="reason" rows="4" maxlength="2000" class="mt-1 w-full rounded border p-2"
                  :aria-invalid="showReasonError" required
                  :aria-describedby="showReasonError ? 'd1-reason-help d1-reason-error' : 'd1-reason-help'"
                  @blur="reasonTouched = true" />
        <p v-if="showReasonError" id="d1-reason-error" class="text-sm text-red-700">{{ t('offb.confirm.reason.error') }}</p>
        <div class="mt-4 flex justify-end gap-2">
          <button ref="firstFocus" type="button" class="rounded border px-4 py-2" @click="close">{{ t('offb.confirm.cancel') }}</button>
          <Button type="button" class="rounded bg-red-700 px-4 py-2 text-white disabled:opacity-50" :disabled="!reasonOk || sending"
                  :label="state === 'confirm' ? t('offb.confirm.submit') : t('offb.confirmRepeat.submit')" @click="submitOffboard" />
        </div>
      </template>

      <!-- D1.3 running -->
      <template v-else-if="state === 'running'">
        <div role="status" :aria-label="t('offb.running.aria')" class="mb-4 h-2 w-full overflow-hidden rounded bg-gray-200">
          <div class="h-2 w-1/3 animate-pulse bg-blue-700" />
        </div>
        <p class="mb-2">{{ repeatRun ? t('offb.running.bodyRepeat', { organization: org }) : t('offb.running.body', { organization: org }) }}</p>
        <p>{{ t('offb.running.keepOpen') }}</p>
      </template>

      <!-- D1.4 to D1.8 results -->
      <template v-else-if="state === 'result' && attempt">
        <h3 ref="heading" tabindex="-1" class="mb-2 text-lg font-semibold" data-testid="result-heading">
          {{ t(`offb.result.${attempt.result.toLowerCase()}.heading`, { organization: org }) }}
        </h3>
        <p class="mb-2">{{ t(`offb.result.${attempt.result.toLowerCase()}.body`, { organization: org }) }}</p>
        <template v-if="attempt.result === 'FORCED' && attempt.forcedRequest">
          <p>{{ t('offb.forced.requestedBy', { requestedBy: attempt.forcedRequest.requestedBy }) }}</p>
          <p>{{ t('offb.forced.confirmedBy', { confirmedBy: attempt.forcedRequest.confirmedBy }) }}</p>
          <p class="whitespace-pre-wrap">{{ t('offb.forced.reason', { reason: attempt.forcedRequest.reason }) }}</p>
        </template>
        <p class="my-2 font-medium" data-testid="status-now">{{ t('offb.result.statusNow', { status: statusNow }) }}</p>
        <h4 class="mt-3 font-semibold">{{ t('offb.result.checks.heading') }}</h4>
        <p v-if="attempt.checks.length === 0">{{ t('offb.result.checks.notRun') }}</p>
        <ul v-else class="mb-2" data-testid="checks">
          <li v-for="c in attempt.checks" :key="c.check" class="py-1" :data-outcome="c.outcome">
            <span aria-hidden="true" class="mr-1 font-bold">{{ MARK[c.outcome] }}</span>
            <span class="font-medium">{{ t(`offb.result.check.${c.check}`) }}:</span> {{ outcomeText(c) }}
            <p v-if="outcomeHelp(c)" class="text-sm text-gray-600">{{ outcomeHelp(c) }}</p>
          </li>
        </ul>
        <template v-if="attempt.result !== 'STOPPED'">
          <p>{{ t('offb.result.revokedCredentials', { revokedCredentials: attempt.revokedCredentials ?? 0 }) }}</p>
          <p>{{ t('offb.result.disabledAccounts', { disabledAccounts: attempt.disabledAccounts ?? 0 }) }}</p>
          <template v-if="attempt.result === 'INTERRUPTED'">
            <p v-if="(attempt.failedRevocations ?? 0) > 0">{{ t('offb.result.failedRevocations', { failedRevocations: attempt.failedRevocations }) }}</p>
            <p v-if="(attempt.failedAccounts ?? 0) > 0">{{ t('offb.result.failedAccounts', { failedAccounts: attempt.failedAccounts }) }}</p>
          </template>
          <p v-if="attempt.notification && attempt.result !== 'INTERRUPTED'" data-testid="notification">
            {{ t('offb.result.notification.label') }}: {{ t(`offb.result.notification.${attempt.notification}`) }}
          </p>
        </template>
        <template v-if="attempt.result === 'STOPPED'">
          <p v-if="anyFailed">{{ t('offb.result.stopped.next.failed', { organization: org }) }}</p>
          <p v-if="anyNotPossible">{{ t('offb.result.stopped.next.notPossible', { organization: org }) }}</p>
          <p v-if="forceable" class="mt-2">{{ t('offb.result.stopped.forcedHint', { organization: org }) }}</p>
        </template>
        <p class="mt-2 font-mono text-sm">{{ t('offb.result.reference', { offboardingId: attempt.id }) }}</p>
        <div class="mt-4 flex justify-end gap-2">
          <button v-if="attempt.result === 'INTERRUPTED'" type="button" class="rounded border px-4 py-2" @click="toRepeat">{{ t('offb.result.repeat') }}</button>
          <button v-if="forceable" type="button" class="rounded border px-4 py-2" @click="toForcedRequest">{{ t('offb.result.requestForced') }}</button>
          <button type="button" class="rounded bg-blue-700 px-4 py-2 text-white" @click="close">{{ t('offb.result.close') }}</button>
        </div>
      </template>

      <!-- D1.7 and D2 errors -->
      <template v-else-if="state === 'error' && error">
        <h3 ref="heading" tabindex="-1" class="mb-2 text-lg font-semibold">{{ t('offb.error.heading') }}</h3>
        <p class="mb-2" data-testid="error-text">{{ t(error.key, { organization: org }) }}</p>
        <template v-if="!(error.status === 401) && !removed">
          <p v-if="reRead" class="font-medium" data-testid="status-now">{{ t('offb.result.statusNow', { status: statusText(reRead.status) }) }}</p>
          <p v-else-if="reReadFailed">{{ t('participants.status.unreadable', { organization: org }) }}</p>
        </template>
        <p v-if="error.instance" class="mt-2 font-mono text-sm">{{ t('offb.error.reference', { instance: error.instance }) }}</p>
        <div class="mt-4 flex justify-end gap-2">
          <button v-if="reRead?.status === 'OFFBOARDING'" type="button" class="rounded border px-4 py-2" @click="toRepeat">{{ t('offb.result.repeat') }}</button>
          <button type="button" class="rounded bg-blue-700 px-4 py-2 text-white" @click="close">{{ t('offb.result.close') }}</button>
        </div>
      </template>

      <!-- D2.1 request -->
      <template v-else-if="state === 'forcedRequest'">
        <p class="mb-2">{{ t('offb.forced.request.intro', { organization: org }) }}</p>
        <ul v-if="lastStopped" class="mb-2">
          <li v-for="c in lastStopped.checks.filter((x) => x.outcome === 'NOT_POSSIBLE')" :key="c.check">
            {{ t(`offb.result.check.${c.check}`) }}: {{ t('offb.result.outcome.NOT_POSSIBLE') }}
          </li>
        </ul>
        <p class="mb-2">{{ t('offb.forced.request.fourEyes') }}</p>
        <p class="mb-2">{{ t('offb.forced.request.notFailed') }}</p>
        <p class="mb-2 font-mono text-sm">{{ t('offb.confirm.participantId', { participantId: pid }) }}</p>
        <label for="d2-reason" class="block font-medium">{{ t('offb.forced.request.reason.label') }}</label>
        <p id="d2-reason-help" class="text-sm text-gray-600">{{ t('offb.forced.request.reason.help') }}</p>
        <textarea id="d2-reason" v-model="reason" rows="4" maxlength="2000" class="mt-1 w-full rounded border p-2"
                  :aria-invalid="showReasonError" required
                  :aria-describedby="showReasonError ? 'd2-reason-help d2-reason-error' : 'd2-reason-help'"
                  @blur="reasonTouched = true" />
        <p v-if="showReasonError" id="d2-reason-error" class="text-sm text-red-700">{{ t('offb.forced.request.reason.error') }}</p>
        <div class="mt-4 flex justify-end gap-2">
          <button ref="firstFocus" type="button" class="rounded border px-4 py-2" @click="close">{{ t('offb.confirm.cancel') }}</button>
          <Button type="button" class="rounded bg-red-700 px-4 py-2 text-white disabled:opacity-50" :disabled="!reasonOk || sending"
                  :label="t('offb.forced.request.submit')" @click="submitForcedRequest" />
        </div>
      </template>

      <!-- D2.2 sent -->
      <template v-else-if="state === 'forcedSent' && forced">
        <h3 ref="heading" tabindex="-1" class="mb-2 text-lg font-semibold">{{ t('offb.forced.pending.heading') }}</h3>
        <p class="mb-2">{{ t('offb.forced.pending.body', { expiresAt: formatDateTime(forced.expiresAt), organization: org }) }}</p>
        <p class="mb-2 whitespace-pre-wrap">{{ t('offb.forced.reason', { reason: forced.reason }) }}</p>
        <p class="font-mono text-sm">{{ t('offb.forced.reference', { requestId: forced.id }) }}</p>
        <div class="mt-4 flex justify-end">
          <button type="button" class="rounded bg-blue-700 px-4 py-2 text-white" @click="close">{{ t('offb.result.close') }}</button>
        </div>
      </template>

      <!-- D2.3 and D2.4 review -->
      <template v-else-if="state === 'review' && forced">
        <p class="mb-2">{{ t('offb.forced.review.intro', { requestedBy: forced.requestedBy, requestedAt: formatDateTime(forced.requestedAt), organization: org }) }}</p>
        <p class="mb-2 whitespace-pre-wrap">{{ t('offb.forced.reason', { reason: forced.reason }) }}</p>
        <p class="mb-2">{{ t('offb.forced.review.expires', { expiresAt: formatDateTime(forced.expiresAt) }) }}</p>
        <template v-if="ownRequest">
          <p class="mb-2" data-testid="own-request">{{ t('offb.forced.review.ownRequest', { organization: org }) }}</p>
        </template>
        <template v-else>
          <p class="mb-2">{{ t('offb.forced.review.effects', { organization: org }) }}</p>
          <p class="mb-2 font-semibold">{{ t('offb.confirm.final', { organization: org }) }}</p>
        </template>
        <p class="font-mono text-sm">{{ t('offb.forced.reference', { requestId: forced.id }) }}</p>
        <div class="mt-4 flex justify-end gap-2">
          <button ref="firstFocus" type="button" class="rounded border px-4 py-2" @click="close">{{ t('offb.result.close') }}</button>
          <button type="button" class="rounded border px-4 py-2" :disabled="sending" @click="submitCancel">{{ t('offb.forced.review.cancelRequest') }}</button>
          <Button v-if="!ownRequest" type="button" class="rounded bg-red-700 px-4 py-2 text-white disabled:opacity-50" :disabled="sending"
                  :label="t('offb.forced.review.confirm')" @click="submitConfirm" />
        </div>
      </template>

      <!-- D2.5 cancelled -->
      <template v-else-if="state === 'cancelled'">
        <h3 ref="heading" tabindex="-1" class="mb-2">{{ t('offb.forced.cancelled') }}</h3>
        <div class="mt-4 flex justify-end">
          <button type="button" class="rounded bg-blue-700 px-4 py-2 text-white" @click="close">{{ t('offb.result.close') }}</button>
        </div>
      </template>
    </div>
  </div>
</template>
