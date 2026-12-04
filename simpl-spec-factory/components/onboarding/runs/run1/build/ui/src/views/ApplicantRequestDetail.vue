<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api, errorText } from '../api'
import { fmtDate, UNIT_LABELS } from '../labels'
import { APPLICANT_HOME } from '../router'
import type { OnboardingRequest } from '../types'
import StatusLabel from '../components/StatusLabel.vue'
import ErrorBox from '../components/ErrorBox.vue'
import Documents from '../components/Documents.vue'
import Comments from '../components/Comments.vue'

const props = defineProps<{ id: string }>()
const router = useRouter()
const req = ref<OnboardingRequest>()
const error = ref('')
const confirmDelete = ref(false)
const credentialId = ref('')
const status = computed(() => req.value?.status?.value)
const inProgress = computed(() => status.value === 'IN_PROGRESS')

async function load() {
  try {
    req.value = await api<OnboardingRequest>('GET', `/v1/onboardingRequests/${props.id}`)
  } catch (e) {
    error.value = errorText(e)
  }
}
async function act(action: () => Promise<unknown>) {
  error.value = ''
  try {
    await action()
    await load()
  } catch (e) {
    error.value = errorText(e)
  }
}
const submit = () => act(() => api('POST', `/v1/onboardingRequests/${props.id}/submit`))
const saveCredential = () =>
  act(() => api('PATCH', `/v1/onboardingRequests/${props.id}`, { credentialId: credentialId.value.trim() }))
/** Redirect only after the deletion is confirmed and has succeeded (D2, SIMPL-31019). */
async function doDelete() {
  error.value = ''
  try {
    await api('DELETE', `/v1/onboardingRequests/${props.id}`)
    await router.push(APPLICANT_HOME)
  } catch (e) {
    error.value = errorText(e)
    confirmDelete.value = false
  }
}
onMounted(load)
</script>
<template>
  <div>
    <RouterLink :to="APPLICANT_HOME" class="text-sm text-blue-700 underline"
      >Back to my onboarding requests</RouterLink
    >
    <ErrorBox :message="error" />
    <div v-if="req" data-testid="request-detail">
      <section class="card">
        <div class="mb-2 flex items-center gap-3">
          <h1 class="text-xl font-semibold" data-testid="request-organization">{{ req.organization }}</h1>
          <StatusLabel :value="status" />
        </div>
        <dl class="grid grid-cols-2 gap-1 text-sm">
          <dt>Participant type</dt>
          <dd>{{ req.participantType?.label }}</dd>
          <dt>Organisation contact email</dt>
          <dd>{{ req.contactEmail }}</dd>
          <dt>Applicant email</dt>
          <dd>{{ req.applicant?.email }}</dd>
          <dt>Request date</dt>
          <dd>{{ fmtDate(req.creationTimestamp) }}</dd>
          <dt>Last update date</dt>
          <dd>{{ fmtDate(req.lastStatusUpdateTimestamp) }}</dd>
          <dt>Expiration timeframe</dt>
          <dd>{{ req.expirationTimeframe }} {{ UNIT_LABELS[req.expirationTimeframeTimeUnit ?? ''] }}</dd>
          <template v-if="req.rejectionCause"
            ><dt>Rejection cause</dt>
            <dd data-testid="rejection-cause">{{ req.rejectionCause }}</dd></template
          >
          <template v-if="req.participantId"
            ><dt>Participant id</dt>
            <dd>{{ req.participantId }}</dd></template
          >
          <template v-if="req.credentialId"
            ><dt>Credential id</dt>
            <dd>{{ req.credentialId }}</dd></template
          >
        </dl>
        <p
          v-if="req.onboardingTemplate?.applicationInstructions"
          class="mt-3 whitespace-pre-wrap rounded bg-slate-100 p-2 text-sm"
          data-testid="application-instructions"
        >
          {{ req.onboardingTemplate.applicationInstructions }}
        </p>
        <div class="mt-3 flex gap-2">
          <button v-if="inProgress" class="btn-primary" data-testid="submit-request" @click="submit">
            Submit
          </button>
          <template v-if="status !== 'APPROVED' && status !== 'REJECTED'">
            <button
              v-if="!confirmDelete"
              class="btn-danger"
              data-testid="delete-request"
              @click="confirmDelete = true"
            >
              Delete
            </button>
            <span v-else class="flex items-center gap-2 text-sm">
              Delete this onboarding request?
              <button class="btn-danger" data-testid="delete-confirm" @click="doDelete">Yes, delete</button>
              <button class="btn" data-testid="delete-cancel" @click="confirmDelete = false">Cancel</button>
            </span>
          </template>
        </div>
        <div v-if="status === 'APPROVED'" class="mt-3 flex items-end gap-2">
          <div>
            <label class="label" for="credentialId">Credential id</label>
            <input
              id="credentialId"
              v-model="credentialId"
              class="input"
              maxlength="255"
              data-testid="credential-id"
            />
          </div>
          <button
            class="btn"
            :disabled="!credentialId.trim()"
            data-testid="credential-save"
            @click="saveCredential"
          >
            Save credential id
          </button>
        </div>
      </section>
      <Documents
        :request-id="req.id"
        :documents="req.documents ?? []"
        :can-edit="inProgress"
        @changed="load"
      />
      <Comments :request-id="req.id" :comments="req.comments ?? []" :can-add="inProgress" @changed="load" />
    </div>
  </div>
</template>
