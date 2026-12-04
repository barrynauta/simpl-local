<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api, errorText } from '../api'
import { fmtDate, UNIT_LABELS } from '../labels'
import type { MimeType, OnboardingRequest, Page } from '../types'
import StatusLabel from '../components/StatusLabel.vue'
import ErrorBox from '../components/ErrorBox.vue'
import Documents from '../components/Documents.vue'
import Comments from '../components/Comments.vue'

const props = defineProps<{ id: string }>()
const router = useRouter()
const req = ref<OnboardingRequest>()
const error = ref('')
const info = ref('')
const rejectionCause = ref('')
const attributes = ref('')
const timeframe = ref(1)
const unit = ref('DAY')
const mimeTypes = ref<MimeType[]>([])
const docDescription = ref('')
const docMimeType = ref('')
const confirmDelete = ref(false)
const status = computed(() => req.value?.status?.value)
const inReview = computed(() => status.value === 'IN_REVIEW')
const finalStatus = computed(() => status.value === 'APPROVED' || status.value === 'REJECTED')

async function load() {
  try {
    req.value = await api<OnboardingRequest>('GET', `/v1/onboardingRequests/${props.id}`)
    attributes.value = (req.value.identityAttributes ?? []).map((a) => a.code).join(', ')
    timeframe.value = req.value.expirationTimeframe ?? 1
    unit.value = req.value.expirationTimeframeTimeUnit ?? 'DAY'
  } catch (e) {
    error.value = errorText(e)
  }
}
async function act(action: () => Promise<unknown>, done = 'Saved') {
  error.value = ''
  info.value = ''
  try {
    await action()
    info.value = done
    await load()
  } catch (e) {
    error.value = errorText(e)
  }
}
const base = `/v1/onboardingRequests/${props.id}`
const approve = () => act(() => api('POST', `${base}/approve`), 'Approved')
const reject = () =>
  act(() => api('POST', `${base}/reject`, { rejectionCause: rejectionCause.value.trim() }), 'Rejected')
const revision = () => act(() => api('POST', `${base}/requestRevision`), 'Revision requested')
const retry = () => act(() => api('POST', `${base}/evaluateFaultRules`), 'Failed rules are evaluated again')
const saveAttributes = () =>
  act(() =>
    api(
      'PUT',
      `${base}/identityAttributes`,
      attributes.value
        .split(',')
        .map((s) => s.trim())
        .filter(Boolean)
        .map((code) => ({ code })),
    ),
  )
const saveTimeframe = () =>
  act(() =>
    api('PATCH', base, {
      expirationTimeframe: Number(timeframe.value),
      expirationTimeframeTimeUnit: unit.value,
    }),
  )
const addDocument = () =>
  act(
    () =>
      api('POST', `${base}/documents`, {
        description: docDescription.value.trim(),
        mimeType: { id: docMimeType.value },
      }),
    'Document requested',
  )
async function doDelete() {
  error.value = ''
  try {
    await api('DELETE', base)
    await router.push('/onboarding/management/onboarding-requests')
  } catch (e) {
    error.value = errorText(e)
    confirmDelete.value = false
  }
}
onMounted(async () => {
  await load()
  try {
    mimeTypes.value = (await api<Page<MimeType>>('GET', '/v1/mimeTypes?page=0&size=100')).content
  } catch {
    /* the list is optional for the page */
  }
})
</script>
<template>
  <div>
    <RouterLink to="/onboarding/management/onboarding-requests" class="text-sm text-blue-700 underline"
      >Back to onboarding requests</RouterLink
    >
    <ErrorBox :message="error" />
    <div
      v-if="info"
      class="mb-3 rounded border border-green-400 bg-green-50 p-2 text-sm"
      data-testid="info-message"
    >
      {{ info }}
    </div>
    <div v-if="req" data-testid="request-detail">
      <section class="card">
        <div class="mb-2 flex items-center gap-3">
          <h1 class="text-xl font-semibold" data-testid="request-organization">{{ req.organization }}</h1>
          <StatusLabel :value="status" />
        </div>
        <dl class="grid grid-cols-2 gap-1 text-sm">
          <dt>Participant type</dt>
          <dd>{{ req.participantType?.label }}</dd>
          <dt>Applicant</dt>
          <dd>
            {{ req.applicant?.firstName }} {{ req.applicant?.lastName }} ({{ req.applicant?.username }})
          </dd>
          <dt>Applicant email</dt>
          <dd>{{ req.applicant?.email }}</dd>
          <dt>Organisation contact email</dt>
          <dd>{{ req.contactEmail }}</dd>
          <dt>Request date</dt>
          <dd>{{ fmtDate(req.creationTimestamp) }}</dd>
          <dt>Last update date</dt>
          <dd>{{ fmtDate(req.lastStatusUpdateTimestamp) }}</dd>
          <template v-if="req.rejectionCause"
            ><dt>Rejection cause</dt>
            <dd data-testid="rejection-cause">{{ req.rejectionCause }}</dd></template
          >
          <template v-if="req.participantId"
            ><dt>Participant id</dt>
            <dd>{{ req.participantId }}</dd></template
          >
        </dl>
        <div v-if="inReview" class="mt-3 flex flex-wrap items-end gap-2">
          <button class="btn-primary" data-testid="approve" @click="approve">Approve</button>
          <button class="btn" data-testid="request-revision" @click="revision">Request revision</button>
          <button class="btn" data-testid="retry-failed-rules" @click="retry">Retry failed rules</button>
          <span class="flex items-end gap-2">
            <span>
              <label class="label" for="cause">Rejection cause</label>
              <input
                id="cause"
                v-model="rejectionCause"
                class="input"
                maxlength="255"
                data-testid="rejection-cause-input"
              />
            </span>
            <button
              class="btn-danger"
              :disabled="!rejectionCause.trim()"
              data-testid="reject"
              @click="reject"
            >
              Reject
            </button>
          </span>
        </div>
        <div v-if="finalStatus" class="mt-3">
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
        </div>
      </section>
      <section class="card grid gap-4 md:grid-cols-2">
        <div>
          <h2 class="mb-2 font-semibold">Identity attributes</h2>
          <label class="label" for="attrs">Codes, separated by commas</label>
          <input
            id="attrs"
            v-model="attributes"
            class="input w-full"
            :disabled="!inReview"
            data-testid="identity-attributes"
          />
          <button
            v-if="inReview"
            class="btn mt-2"
            data-testid="identity-attributes-save"
            @click="saveAttributes"
          >
            Save identity attributes
          </button>
        </div>
        <div>
          <h2 class="mb-2 font-semibold">Expiration timeframe</h2>
          <div class="flex gap-2">
            <input
              v-model.number="timeframe"
              type="number"
              min="1"
              max="1000"
              class="input w-24"
              :disabled="finalStatus"
              data-testid="timeframe"
            />
            <select v-model="unit" class="input" :disabled="finalStatus" data-testid="timeframe-unit">
              <option v-for="(l, u) in UNIT_LABELS" :key="u" :value="u">{{ l }}</option>
            </select>
            <button v-if="!finalStatus" class="btn" data-testid="timeframe-save" @click="saveTimeframe">
              Save
            </button>
          </div>
        </div>
        <div v-if="inReview" class="md:col-span-2">
          <h2 class="mb-2 font-semibold">Request additional document</h2>
          <div class="flex flex-wrap items-end gap-2">
            <span
              ><label class="label" for="doc-desc">Description</label
              ><input
                id="doc-desc"
                v-model="docDescription"
                class="input"
                maxlength="255"
                data-testid="additional-document-description"
            /></span>
            <span>
              <label class="label" for="doc-mime">MIME type</label>
              <select
                id="doc-mime"
                v-model="docMimeType"
                class="input"
                data-testid="additional-document-mime-type"
              >
                <option disabled value="">Choose</option>
                <option v-for="m in mimeTypes" :key="m.id" :value="m.id">{{ m.value }}</option>
              </select>
            </span>
            <button
              class="btn"
              :disabled="!docDescription.trim() || !docMimeType"
              data-testid="additional-document-add"
              @click="addDocument"
            >
              Request document
            </button>
          </div>
        </div>
      </section>
      <Documents :request-id="req.id" :documents="req.documents ?? []" :can-edit="false" @changed="load" />
      <Comments :request-id="req.id" :comments="req.comments ?? []" :can-add="inReview" @changed="load" />
    </div>
  </div>
</template>
