<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api, ApiError, errorText, type Doc, type EidasAttribute, type OnboardingRequest } from '../api'
import { PARTICIPANT, STATUS, UNIT, fmt, expiry, hasRequestedDocuments } from '../labels'
import { session } from '../auth'
import StatusLabel from '../components/StatusLabel.vue'
import CommentsPanel from '../components/CommentsPanel.vue'
import ConfirmDialog from '../components/ConfirmDialog.vue'
import EidasDialog from '../components/EidasDialog.vue'
import DocumentDownload from '../components/DocumentDownload.vue'

const MAX_BYTES = 10 * 1024 * 1024
const route = useRoute()
const router = useRouter()
const id = route.params.id as string
const r = ref<OnboardingRequest>()
const denied = ref(false)
const error = ref('')
const feedback = ref('')
const uploadError = ref<Record<string, string>>({})
const confirmSubmit = ref(false)
const confirmDelete = ref(false)
const eidasOpen = ref(false)
const eidasAttrs = ref<EidasAttribute[]>([])
const eidasError = ref('')
const eidasRetrieveError = ref('')
const busy = ref(false)

const status = computed(() => r.value?.status.value ?? '')
const editable = computed(() => status.value === 'IN_PROGRESS')
const isEidasUser = computed(() => session.authProvider === 'EIDAS')
const missingMandatory = computed(() => !!r.value?.documents.some((d) => d.mandatory && !d.hasContent))
const canDelete = computed(() => ['IN_PROGRESS', 'IN_REVIEW', 'EVALUATING'].includes(status.value))
const docType = (d: Doc) => d.type ?? d.documentTemplate?.type ?? 'UPLOAD'

async function load() {
  try {
    r.value = await api.get<OnboardingRequest>(`/v1/onboardingRequests/${id}`)
  } catch (e) {
    if (e instanceof ApiError && (e.status === 404 || e.status === 403)) denied.value = true
    else error.value = errorText(e)
  }
}
onMounted(load)

function readBase64(f: File): Promise<string> {
  return new Promise((resolve, reject) => {
    const fr = new FileReader()
    fr.onload = () => resolve(String(fr.result).split(',')[1] ?? '')
    fr.onerror = () => reject(fr.error)
    fr.readAsDataURL(f)
  })
}

async function upload(d: Doc, ev: Event) {
  const input = ev.target as HTMLInputElement
  const f = input.files?.[0]
  uploadError.value = { ...uploadError.value, [d.id]: '' }
  if (!f) return
  try {
    if (f.size === 0 || f.size > MAX_BYTES) throw new Error('size')
    const content = await readBase64(f)
    r.value = await api.patch<OnboardingRequest>(`/v1/onboardingRequests/${id}/documents`, { id: d.id, filename: f.name, content })
  } catch {
    // SIMPL-4650/AC6: one fixed message for every upload failure.
    uploadError.value = { ...uploadError.value, [d.id]: 'Error uploading file, try again' }
  } finally {
    input.value = ''
  }
}

async function doSubmit() {
  confirmSubmit.value = false
  busy.value = true
  feedback.value = ''
  error.value = ''
  try {
    r.value = await api.post<OnboardingRequest>(`/v1/onboardingRequests/${id}/submit`)
    feedback.value = `The request was submitted. Status: ${STATUS[r.value.status.value!]}.`
  } catch (e) {
    error.value = errorText(e)
  } finally {
    busy.value = false
  }
}

async function doDelete() {
  confirmDelete.value = false
  error.value = ''
  try {
    await api.del(`/v1/onboardingRequests/${id}`)
    await router.push('/onboarding/application/onboarding-requests')
  } catch (e) {
    error.value = errorText(e)
  }
}

async function retrieveEidas(d: Doc) {
  eidasRetrieveError.value = ''
  busy.value = true
  try {
    await api.post(`/v1/onboardingRequests/${id}/documents/${d.id}/eidasAttributes`)
    await load()
  } catch (e) {
    eidasRetrieveError.value = errorText(e)
  } finally {
    busy.value = false
  }
}

async function viewEidas(d: Doc) {
  eidasError.value = ''
  eidasAttrs.value = []
  try {
    eidasAttrs.value = await api.get<EidasAttribute[]>(`/v1/onboardingRequests/${id}/documents/${d.id}/eidasAttributes`)
  } catch (e) {
    eidasError.value = errorText(e)
  }
  eidasOpen.value = true
}
</script>

<template>
  <section v-if="denied" class="card max-w-xl mx-auto space-y-2" data-testid="no-permission">
    <h1 class="text-xl font-semibold">Access denied</h1>
    <p>You do not have the permissions to see this page.</p>
  </section>
  <section v-else-if="r" class="space-y-4">
    <div class="flex flex-wrap items-center justify-between gap-2">
      <h1 class="text-xl font-semibold" data-testid="organization">{{ r.organization }}</h1>
      <div class="flex gap-2">
        <button class="btn btn-primary" :disabled="!editable || missingMandatory || busy" data-testid="submit-request" @click="confirmSubmit = true">Submit</button>
        <button class="btn btn-danger" :disabled="!canDelete" data-testid="delete-request" @click="confirmDelete = true">Delete</button>
      </div>
    </div>
    <p v-if="feedback" class="success" data-testid="feedback">{{ feedback }}</p>
    <p v-if="error" class="error" data-testid="error">{{ error }}</p>

    <div class="card grid grid-cols-1 gap-2 md:grid-cols-2" data-testid="summary">
      <div><span class="label">Status</span><StatusLabel :status="status" :requested="hasRequestedDocuments(r)" /></div>
      <div><span class="label">Participant Type</span><span data-testid="participant-type">{{ PARTICIPANT[r.participantType.value!] }}</span></div>
      <div><span class="label">Organisation contact email</span><span data-testid="contact-email">{{ r.contactEmail }}</span></div>
      <div><span class="label">Request date</span><span data-testid="request-date">{{ fmt(r.creationTimestamp) }}</span></div>
      <div><span class="label">Last update date</span><span data-testid="last-update">{{ fmt(r.lastStatusUpdateTimestamp) }}</span></div>
      <div v-if="editable"><span class="label">Expiration date</span>
        <span data-testid="expiration">{{ fmt(expiry(r.lastStatusUpdateTimestamp, r.expirationTimeframe, r.expirationTimeframeTimeUnit)) }}</span>
        <span class="block text-xs text-slate-500">Submit the request before this date to start the review ({{ r.expirationTimeframe }} {{ UNIT[r.expirationTimeframeTimeUnit] }} without a status change).</span>
      </div>
    </div>

    <div v-if="r.onboardingTemplate?.applicationInstructions" class="card" data-testid="instructions">
      <h2 class="font-semibold">Application instructions</h2>
      <p class="whitespace-pre-wrap">{{ r.onboardingTemplate.applicationInstructions }}</p>
    </div>

    <div v-if="status === 'REJECTED'" class="card" data-testid="rejection">
      <h2 class="font-semibold">Rejection cause</h2>
      <p class="whitespace-pre-wrap" data-testid="rejection-cause">{{ r.rejectionCause }}</p>
      <p class="text-xs text-slate-500">Rejected on {{ fmt(r.lastStatusUpdateTimestamp) }}</p>
    </div>

    <div class="card space-y-3" data-testid="documents">
      <h2 class="font-semibold">Documents</h2>
      <p v-if="status === 'IN_REVIEW' && hasRequestedDocuments(r)" class="notice" data-testid="upload-after-review">
        Additional documents were requested. You can upload them once the review has been completed and the request is back in progress.
      </p>
      <div v-for="d in r.documents" :key="d.id" class="rounded border border-slate-200 p-3 space-y-1" data-testid="document">
        <div class="flex flex-wrap items-center justify-between gap-2">
          <div>
            <span class="font-medium" data-testid="document-name">{{ d.documentTemplate?.name ?? 'Additional document' }}</span>
            <span v-if="d.mandatory" class="ml-1 text-xs text-red-700">mandatory</span>
            <p class="text-sm" data-testid="document-description">{{ d.description ?? d.documentTemplate?.description }}</p>
            <p class="text-xs text-slate-500">Expected type: <span data-testid="document-mime">{{ d.mimeType?.value }}</span></p>
            <p v-if="d.hasContent" class="text-xs text-slate-600" data-testid="document-uploaded">{{ d.filename }} · uploaded {{ fmt(d.updateTimestamp) }}</p>
          </div>
          <DocumentDownload v-if="d.hasContent && docType(d) !== 'EIDAS'" :request-id="r.id" :doc="d" />
        </div>
        <template v-if="docType(d) === 'EIDAS'">
          <p v-if="!isEidasUser" class="notice" data-testid="eidas-only-note">Only users authenticated via eIDAS can upload this document.</p>
          <div v-else class="flex gap-2">
            <button v-if="!d.hasContent" class="btn btn-primary" :disabled="!editable || busy" data-testid="eidas-retrieve" @click="retrieveEidas(d)">Retrieve My eIDAS Data</button>
            <button v-else class="btn" data-testid="eidas-view" @click="viewEidas(d)">View My eIDAS Data</button>
          </div>
          <p v-if="eidasRetrieveError" class="error" data-testid="eidas-error">{{ eidasRetrieveError }}</p>
        </template>
        <template v-else>
          <input type="file" :accept="d.mimeType?.value" :disabled="!editable" class="text-sm" data-testid="document-upload" @change="upload(d, $event)" />
          <p v-if="uploadError[d.id]" class="error" data-testid="upload-error">{{ uploadError[d.id] }}</p>
        </template>
      </div>
    </div>

    <CommentsPanel :request-id="r.id" :comments="r.comments" :enabled="editable" @updated="(x) => (r = x)" />

    <ConfirmDialog :visible="confirmSubmit" title="Submit the request" confirm-label="Submit" @confirm="doSubmit" @cancel="confirmSubmit = false">
      <p>Submit this onboarding request for review? You cannot change it while it is being reviewed.</p>
    </ConfirmDialog>
    <ConfirmDialog :visible="confirmDelete" title="Delete" confirm-label="Delete" danger @confirm="doDelete" @cancel="confirmDelete = false">
      <p data-testid="delete-text">You are about to delete this onboarding request for the organisation {{ r.organization }}. The onboarding request and all the linked documents will be deleted. Do you wish to proceed?</p>
    </ConfirmDialog>
    <EidasDialog :visible="eidasOpen" :attributes="eidasAttrs" :error="eidasError" @close="eidasOpen = false" />
  </section>
  <p v-else-if="error" class="error">{{ error }}</p>
</template>
