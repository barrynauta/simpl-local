<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Dialog from 'primevue/dialog'
import { api, ApiError, errorText, type Doc, type EidasAttribute, type MimeType, type OnboardingRequest, type Page, type Template } from '../api'
import { PARTICIPANT, STATUS, EXEC, fmt } from '../labels'
import StatusLabel from '../components/StatusLabel.vue'
import CommentsPanel from '../components/CommentsPanel.vue'
import ConfirmDialog from '../components/ConfirmDialog.vue'
import EidasDialog from '../components/EidasDialog.vue'
import DocumentDownload from '../components/DocumentDownload.vue'

const REVIEW_MSG = 'Make sure to click the "Request review" button to allow the applicant to upload this document.'
const route = useRoute()
const router = useRouter()
const id = route.params.id as string
const r = ref<OnboardingRequest>()
const notFound = ref(false)
const tab = ref<'recap' | 'documents' | 'attributes'>('recap')
const error = ref('')
const feedback = ref('')
const busy = ref(false)
const dialog = ref<'' | 'approve' | 'reject' | 'revision' | 'delete' | 'retry'>('')
const rejectionCause = ref('')
// Additional document request (SIMPL-4649, D11)
const addDocOpen = ref(false)
const mimeTypes = ref<MimeType[]>([])
const newDocMime = ref('')
const newDocDescription = ref('')
const addDocError = ref('')
// Identity attributes (SIMPL-8228, D17)
const attrs = ref<string[]>([])
const attrsDirty = ref(false)
const addAttrOpen = ref(false)
const newAttr = ref('')
const knownCodes = ref<string[]>([])
const attrError = ref('')
// eIDAS view (SIMPL-21599)
const eidasOpen = ref(false)
const eidasAttrs = ref<EidasAttribute[]>([])
const eidasError = ref('')

const status = computed(() => r.value?.status.value ?? '')
const inReview = computed(() => status.value === 'IN_REVIEW')
const executions = computed(() => r.value?.documents.flatMap((d) => d.ruleExecutions ?? []) ?? [])
const hasFault = computed(() => executions.value.some((e) => e.status === 'FAULT'))
const canDelete = computed(() => ['APPROVED', 'REJECTED'].includes(status.value))
const suggestions = computed(() => knownCodes.value.filter((c) => !attrs.value.includes(c)))
const docType = (d: Doc) => d.type ?? d.documentTemplate?.type ?? 'UPLOAD'
const requested = (d: Doc) => !d.documentTemplate

async function load() {
  try {
    r.value = await api.get<OnboardingRequest>(`/v1/onboardingRequests/${id}`)
    attrs.value = r.value.identityAttributes.map((a) => a.code)
    attrsDirty.value = false
  } catch (e) {
    if (e instanceof ApiError && e.status === 404) notFound.value = true
    else error.value = errorText(e)
  }
}
onMounted(async () => {
  await load()
  // Suggestions for the attribute picker: the codes used by the procedure templates (the catalogue itself is in SAP, D73).
  try {
    const templates = await api.get<Template[]>('/v1/onboardingProcedureTemplates')
    knownCodes.value = [...new Set(templates.flatMap((t) => t.identityAttributes.map((a) => a.code)))].sort()
  } catch { /* free text only */ }
})

async function act(fn: () => Promise<OnboardingRequest | void>, done: string) {
  dialog.value = ''
  busy.value = true
  error.value = ''
  feedback.value = ''
  try {
    const out = await fn()
    if (out) r.value = out
    else await load()
    feedback.value = `${done} Status: ${STATUS[r.value!.status.value!]}.`
  } catch (e) {
    error.value = errorText(e)
    await load()
  } finally {
    busy.value = false
  }
}
const approve = () => act(() => api.post<OnboardingRequest>(`/v1/onboardingRequests/${id}/approve`), 'The request was approved.')
const reject = () => act(() => api.post<OnboardingRequest>(`/v1/onboardingRequests/${id}/reject`, { rejectionCause: rejectionCause.value.trim() }), 'The request was rejected.')
const revision = () => act(() => api.post<OnboardingRequest>(`/v1/onboardingRequests/${id}/requestRevision`), 'A revision was requested from the applicant.')
const retry = () => act(() => api.post<void>(`/v1/onboardingRequests/${id}/evaluateFaultRules`), 'The failed rules are running again.')

async function remove() {
  dialog.value = ''
  error.value = ''
  try {
    await api.del(`/v1/onboardingRequests/${id}`)
    await router.push('/onboarding/administration')
  } catch (e) {
    error.value = errorText(e)
  }
}

async function openAddDoc() {
  addDocError.value = ''
  newDocMime.value = ''
  newDocDescription.value = ''
  try {
    const p = await api.get<Page<MimeType>>('/v1/mimeTypes?size=100&sort=value,ASC')
    mimeTypes.value = p.content
  } catch (e) {
    addDocError.value = errorText(e)
  }
  addDocOpen.value = true
}
async function addDoc() {
  addDocError.value = ''
  try {
    r.value = await api.post<OnboardingRequest>(`/v1/onboardingRequests/${id}/documents`, {
      description: newDocDescription.value.trim(), mimeType: { id: newDocMime.value },
    })
    addDocOpen.value = false
    feedback.value = 'The additional document was requested.'
  } catch (e) {
    addDocError.value = errorText(e)
  }
}

function addAttr() {
  const c = newAttr.value.trim()
  if (c && !attrs.value.includes(c)) { attrs.value.push(c); attrsDirty.value = true }
  newAttr.value = ''
  addAttrOpen.value = false
}
function removeAttr(c: string) {
  attrs.value = attrs.value.filter((x) => x !== c)
  attrsDirty.value = true
}
async function saveAttrs() {
  attrError.value = ''
  try {
    await api.put(`/v1/onboardingRequests/${id}/identityAttributes`, attrs.value.map((code) => ({ code })))
    await load()
    feedback.value = 'The identity attributes were saved.'
  } catch (e) {
    attrError.value = errorText(e)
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
  <section v-if="notFound" class="card max-w-xl mx-auto" data-testid="not-found">
    <h1 class="text-xl font-semibold">Onboarding request not found</h1>
    <RouterLink to="/onboarding/administration" class="text-blue-700 underline">Back to the list</RouterLink>
  </section>
  <section v-else-if="r" class="space-y-4">
    <div class="flex flex-wrap items-center justify-between gap-2">
      <h1 class="text-xl font-semibold" data-testid="organization">{{ r.organization }}</h1>
      <div class="flex flex-wrap gap-2">
        <button class="btn btn-primary" :disabled="!inReview || busy" data-testid="approve" @click="dialog = 'approve'">Approve</button>
        <button class="btn btn-danger" :disabled="!inReview || busy" data-testid="reject" @click="rejectionCause = ''; dialog = 'reject'">Reject</button>
        <button class="btn" :disabled="!inReview || busy" data-testid="request-revision" @click="dialog = 'revision'">Request Revision</button>
        <button v-if="inReview && hasFault" class="btn" :disabled="busy" data-testid="retry-failed" @click="dialog = 'retry'">Retry Failed Rules</button>
        <button class="btn btn-danger" :disabled="!canDelete" data-testid="delete-request" @click="dialog = 'delete'">Delete</button>
      </div>
    </div>
    <p v-if="feedback" class="success" data-testid="feedback">{{ feedback }}</p>
    <p v-if="error" class="error" data-testid="error">{{ error }}</p>

    <div class="card grid grid-cols-1 gap-2 md:grid-cols-3" data-testid="header">
      <div><span class="label">Status</span><StatusLabel :status="status" /></div>
      <div><span class="label">Applicant email</span><span data-testid="applicant-email">{{ r.applicant.email }}</span></div>
      <div><span class="label">Participant Type</span><span data-testid="participant-type">{{ PARTICIPANT[r.participantType.value!] }}</span></div>
      <div><span class="label">Organisation contact email</span><span data-testid="contact-email">{{ r.contactEmail }}</span></div>
      <div><span class="label">Request Date</span><span>{{ fmt(r.creationTimestamp) }}</span></div>
      <div><span class="label">Last update date</span><span>{{ fmt(r.lastStatusUpdateTimestamp) }}</span></div>
    </div>
    <div v-if="status === 'REJECTED'" class="card" data-testid="rejection">
      <h2 class="font-semibold">Rejection cause</h2>
      <p class="whitespace-pre-wrap">{{ r.rejectionCause }}</p>
      <p class="text-xs text-slate-500">Rejected on {{ fmt(r.lastStatusUpdateTimestamp) }}</p>
    </div>

    <nav class="flex gap-1" role="tablist">
      <button :class="['tab', tab === 'recap' && 'tab-active']" role="tab" data-testid="tab-recap" @click="tab = 'recap'">Recap</button>
      <button :class="['tab', tab === 'documents' && 'tab-active']" role="tab" data-testid="tab-documents" @click="tab = 'documents'">Documents</button>
      <button :class="['tab', tab === 'attributes' && 'tab-active']" role="tab" data-testid="tab-attributes" @click="tab = 'attributes'">Identity Attributes</button>
    </nav>

    <div v-if="tab === 'recap'" class="card space-y-2" data-testid="recap">
      <p><span class="label">Applicant</span>{{ [r.applicant.firstName, r.applicant.lastName].filter(Boolean).join(' ') }} ({{ r.applicant.username }})</p>
      <div><span class="label">Identity attributes</span>
        <ul class="flex flex-wrap gap-1"><li v-for="a in r.identityAttributes" :key="a.code" class="badge bg-slate-100">{{ a.code }}</li></ul>
        <p v-if="r.identityAttributes.length === 0" class="text-slate-500">No identity attributes.</p>
      </div>
    </div>

    <div v-if="tab === 'documents'" class="card space-y-3" data-testid="documents">
      <div class="flex justify-end">
        <button class="btn" :disabled="!inReview" data-testid="request-document" @click="openAddDoc">Request additional document</button>
      </div>
      <div v-for="d in r.documents" :key="d.id" class="rounded border border-slate-200 p-3 space-y-1" data-testid="document">
        <div class="flex flex-wrap items-center justify-between gap-2">
          <div>
            <span class="font-medium">{{ d.documentTemplate?.name ?? 'Additional document' }}</span>
            <span v-if="d.mandatory" class="ml-1 text-xs text-red-700">mandatory</span>
            <p class="text-sm">{{ d.description ?? d.documentTemplate?.description }}</p>
            <p class="text-xs text-slate-500">Expected type: {{ d.mimeType?.value }}</p>
            <p v-if="d.hasContent" class="text-xs text-slate-600">{{ d.filename }} · uploaded {{ fmt(d.updateTimestamp) }}</p>
          </div>
          <button v-if="docType(d) === 'EIDAS' && d.hasContent" class="btn" data-testid="eidas-view" @click="viewEidas(d)">View eIDAS Data</button>
          <DocumentDownload v-else-if="d.hasContent" :request-id="r.id" :doc="d" />
        </div>
        <template v-if="requested(d) && !d.hasContent">
          <p v-if="inReview" class="notice" data-testid="requested-note">{{ REVIEW_MSG }}</p>
          <p v-else class="notice" data-testid="requested-note">The applicant has not uploaded this document yet.</p>
        </template>
        <ul v-if="d.ruleExecutions?.length" class="text-sm" data-testid="executions">
          <li v-for="e in d.ruleExecutions" :key="e.id">{{ e.name }}: <span :data-testid="`exec-${e.status}`">{{ EXEC[e.status] ?? e.status }}</span>
            <span v-for="(m, i) in e.remarks ?? []" :key="i" class="block pl-4 text-xs text-slate-600">{{ m.message }}</span></li>
        </ul>
      </div>
    </div>

    <div v-if="tab === 'attributes'" class="card space-y-3" data-testid="attributes">
      <ul class="space-y-1">
        <li v-for="c in attrs" :key="c" class="flex items-center justify-between rounded border border-slate-200 px-2 py-1" data-testid="attribute">
          <span>{{ c }}</span>
          <button class="text-red-700" :disabled="!inReview" title="Remove" aria-label="Remove" data-testid="attribute-remove" @click="removeAttr(c)">🗑</button>
        </li>
        <li v-if="attrs.length === 0" class="text-slate-500">No identity attributes.</li>
      </ul>
      <div class="flex gap-2">
        <button class="btn" :disabled="!inReview" data-testid="add-attribute" @click="addAttrOpen = true">Add Attribute</button>
        <button class="btn btn-primary" :disabled="!inReview || !attrsDirty" data-testid="save-attributes" @click="saveAttrs">SAVE</button>
      </div>
      <p v-if="attrError" class="error" data-testid="attribute-error">{{ attrError }}</p>
    </div>

    <CommentsPanel :request-id="r.id" :comments="r.comments" :enabled="inReview" @updated="(x) => (r = x)" />

    <ConfirmDialog :visible="dialog === 'approve'" title="Approve" confirm-label="Approve" :disabled="r.identityAttributes.length === 0" @confirm="approve" @cancel="dialog = ''">
      <p v-if="r.identityAttributes.length === 0" class="notice" data-testid="approve-no-attributes">This request has no identity attributes. A participant cannot be onboarded without identity attributes: add at least one on the Identity Attributes tab first.</p>
      <p v-else>Approve the onboarding request of {{ r.organization }}? The participant will be onboarded with the identity attributes {{ r.identityAttributes.map((a) => a.code).join(', ') }}.</p>
    </ConfirmDialog>
    <ConfirmDialog :visible="dialog === 'reject'" title="Reject" confirm-label="Reject" danger :disabled="!rejectionCause.trim() || rejectionCause.length > 255" @confirm="reject" @cancel="dialog = ''">
      <label class="block"><span class="label">Rejection cause</span>
        <textarea v-model="rejectionCause" class="field h-24" maxlength="255" data-testid="rejection-input"></textarea></label>
    </ConfirmDialog>
    <ConfirmDialog :visible="dialog === 'revision'" title="Request Revision" confirm-label="Request Revision" @confirm="revision" @cancel="dialog = ''">
      <p>Send the request back to the applicant? The status becomes In progress and the applicant can change it again.</p>
    </ConfirmDialog>
    <ConfirmDialog :visible="dialog === 'retry'" title="Retry Failed Rules" confirm-label="Retry Failed Rules" @confirm="retry" @cancel="dialog = ''">
      <p>Run the failed validation rules again?</p>
    </ConfirmDialog>
    <ConfirmDialog :visible="dialog === 'delete'" title="Delete" confirm-label="Delete" danger @confirm="remove" @cancel="dialog = ''">
      <p v-if="status === 'REJECTED'" data-testid="delete-text">You are about to delete a rejected onboarding request for the organisation {{ r.organization }}. Do you wish to proceed?</p>
      <p v-else data-testid="delete-text">You are about to delete an onboarding request for an onboarded participant. The onboarding request and all the linked documents will be deleted, but the participant for the organisation {{ r.organization }} will keep operating in the data space. Do you wish to proceed?</p>
    </ConfirmDialog>

    <Dialog :visible="addDocOpen" modal header="Request additional document" @update:visible="(v: boolean) => (addDocOpen = v)">
      <div class="space-y-3" data-testid="add-document-dialog">
        <p class="notice">{{ REVIEW_MSG }}</p>
        <label class="block"><span class="label">MIME type</span>
          <select v-model="newDocMime" class="field" data-testid="add-document-mime">
            <option value="" disabled>Select a MIME type</option>
            <option v-for="m in mimeTypes" :key="m.id" :value="m.id">{{ m.value }}</option>
          </select></label>
        <label class="block"><span class="label">Description</span>
          <input v-model="newDocDescription" class="field" maxlength="255" data-testid="add-document-description" /></label>
        <p v-if="addDocError" class="error">{{ addDocError }}</p>
      </div>
      <template #footer>
        <button class="btn" @click="addDocOpen = false">Cancel</button>
        <button class="btn btn-primary" :disabled="!newDocMime || !newDocDescription.trim()" data-testid="add-document-submit" @click="addDoc">Request document</button>
      </template>
    </Dialog>
    <Dialog :visible="addAttrOpen" modal header="Add Attribute" @update:visible="(v: boolean) => (addAttrOpen = v)">
      <label class="block"><span class="label">Identity attribute code</span>
        <input v-model="newAttr" class="field" list="attr-codes" maxlength="255" data-testid="add-attribute-input" />
        <datalist id="attr-codes"><option v-for="c in suggestions" :key="c" :value="c" /></datalist></label>
      <template #footer>
        <button class="btn" @click="addAttrOpen = false">Cancel</button>
        <button class="btn btn-primary" :disabled="!newAttr.trim()" data-testid="add-attribute-submit" @click="addAttr">Add</button>
      </template>
    </Dialog>
    <EidasDialog :visible="eidasOpen" :attributes="eidasAttrs" :error="eidasError" @close="eidasOpen = false" />
  </section>
  <p v-else-if="error" class="error">{{ error }}</p>
</template>
