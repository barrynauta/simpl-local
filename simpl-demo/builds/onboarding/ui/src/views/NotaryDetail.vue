<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { api, ApiError, errorText } from '../lib/api';
import {
  additionalDocumentsRequested,
  documentName,
  EXECUTION_LABELS,
  formatDate,
  isEidasDocument,
  isRequestedSlot,
  participantTypeLabel,
} from '../lib/labels';
import { downloadDocument } from '../lib/files';
import { loadCatalogue } from '../lib/catalogue';
import { allManagedMimeTypes } from '../lib/mimeTypes';
import { notify } from '../lib/ui';
import StatusCell from '../components/StatusCell.vue';
import CommentsPanel from '../components/CommentsPanel.vue';
import ConfirmDialog from '../components/ConfirmDialog.vue';
import AppDialog from '../components/AppDialog.vue';
import EidasDialog from '../components/EidasDialog.vue';
import TabBar from '../components/TabBar.vue';
import AttributePicker from '../components/AttributePicker.vue';
import type {
  EidasAttribute,
  IdentityAttribute,
  MimeType,
  OnboardingRequest,
  RequestDocument,
} from '../lib/types';

const props = defineProps<{ id: string }>();
const router = useRouter();
const req = ref<OnboardingRequest | null>(null);
const notFound = ref(false);
const loadError = ref('');
const tab = ref('recap');
const busy = ref(false);
const savedAttributes = ref<string[]>([]);
const attributes = ref<string[]>([]);
const catalogue = ref<string[] | null>(null);
const showPicker = ref(false);
const showApprove = ref(false);
const showNoAttributes = ref(false);
const showInvalidAttributes = ref(false);
const invalidCodes = ref<string[]>([]);
const showReject = ref(false);
const rejectionCause = ref('');
const showRevision = ref(false);
const showDelete = ref(false);
const showRequestDoc = ref(false);
const newDocDescription = ref('');
const newDocMime = ref('');
const mimeTypes = ref<MimeType[]>([]);
const eidasAttributes = ref<EidasAttribute[]>([]);
const showEidas = ref(false);
let timer: number | undefined;

const tabs = [
  { key: 'recap', label: 'Recap' },
  { key: 'documents', label: 'Documents' },
  { key: 'attributes', label: 'Identity Attributes' },
];
const status = computed(() => req.value?.status?.value);
const inReview = computed(() => status.value === 'IN_REVIEW');
const documents = computed(() => req.value?.documents ?? []);
const hasFault = computed(() =>
  documents.value.some((d) => (d.ruleExecutions ?? []).some((x) => x.status === 'FAULT')),
);
const canDelete = computed(() => status.value === 'APPROVED' || status.value === 'REJECTED');
const attributesDirty = computed(
  () => JSON.stringify(attributes.value) !== JSON.stringify(savedAttributes.value),
);
const causeError = computed(() => {
  const v = rejectionCause.value.trim();
  if (!v) return 'The rejection cause is required.';
  if (rejectionCause.value.length > 255) return 'The rejection cause must be at most 255 characters.';
  return '';
});

const deleteText = computed(() =>
  status.value === 'APPROVED'
    ? `You are about to delete an onboarding request for an onboarded participant. The onboarding request and all the linked documents will be deleted, but the participant for the organisation ${req.value?.organization ?? ''} will keep operating in the data space. Do you wish to proceed?`
    : `You are about to delete a rejected onboarding request for the organisation ${req.value?.organization ?? ''}. Do you wish to proceed?`,
);
const invalidText = computed(
  () =>
    `Attributes ${invalidCodes.value.join(', ')} are no longer valid for this data space. Do you wish to continue without these attributes?`,
);

async function load(): Promise<void> {
  try {
    req.value = await api<OnboardingRequest>('GET', `/v1/onboardingRequests/${props.id}`);
    loadError.value = '';
  } catch (e) {
    if (e instanceof ApiError && (e.status === 404 || e.status === 400)) {
      notFound.value = true;
      return;
    }
    loadError.value = errorText(e);
  }
}

async function loadAttributes(): Promise<void> {
  try {
    const list = await api<IdentityAttribute[]>(
      'GET',
      `/v1/onboardingRequests/${props.id}/identityAttributes`,
    );
    savedAttributes.value = list.map((a) => a.code);
    attributes.value = [...savedAttributes.value];
  } catch {
    savedAttributes.value = (req.value?.identityAttributes ?? []).map((a) => a.code);
    attributes.value = [...savedAttributes.value];
  }
}

async function act(path: string, body: unknown, success: string): Promise<boolean> {
  busy.value = true;
  try {
    req.value = await api<OnboardingRequest>('POST', `/v1/onboardingRequests/${props.id}/${path}`, body);
    notify(success);
    return true;
  } catch (e) {
    notify(errorText(e), 'error');
    await load();
    return false;
  } finally {
    busy.value = false;
  }
}

function startApprove(): void {
  if (savedAttributes.value.length === 0) {
    showNoAttributes.value = true;
    return;
  }
  if (catalogue.value) {
    invalidCodes.value = savedAttributes.value.filter((c) => !catalogue.value!.includes(c));
    if (invalidCodes.value.length > 0) {
      showInvalidAttributes.value = true;
      return;
    }
  }
  showApprove.value = true;
}

async function continueWithoutInvalid(): Promise<void> {
  const keep = savedAttributes.value.filter((c) => !invalidCodes.value.includes(c));
  showInvalidAttributes.value = false;
  if (keep.length === 0) {
    showNoAttributes.value = true;
    return;
  }
  if (await saveAttributes(keep)) showApprove.value = true;
}

async function approve(): Promise<void> {
  await act('approve', undefined, 'The onboarding request has been approved.');
  showApprove.value = false;
}
async function reject(): Promise<void> {
  if (causeError.value) return;
  await act(
    'reject',
    { rejectionCause: rejectionCause.value.trim() },
    'The onboarding request has been rejected.',
  );
  showReject.value = false;
}
async function requestRevision(): Promise<void> {
  await act('requestRevision', undefined, 'A revision of the onboarding request has been requested.');
  showRevision.value = false;
}
async function retryFailed(): Promise<void> {
  await act('evaluateFaultRules', undefined, 'The failed rules are evaluated again.');
}

async function remove(): Promise<void> {
  busy.value = true;
  try {
    await api('DELETE', `/v1/onboardingRequests/${props.id}`);
    showDelete.value = false;
    notify('The onboarding request has been deleted.');
    await router.push('/onboarding/administration');
  } catch (e) {
    showDelete.value = false;
    notify(errorText(e), 'error');
  } finally {
    busy.value = false;
  }
}

async function openRequestDoc(): Promise<void> {
  newDocDescription.value = '';
  newDocMime.value = '';
  showRequestDoc.value = true;
  try {
    mimeTypes.value = await allManagedMimeTypes();
  } catch (e) {
    notify(errorText(e), 'error');
  }
}
const requestDocValid = computed(
  () =>
    newDocDescription.value.trim().length > 0 &&
    newDocDescription.value.length <= 255 &&
    newDocMime.value !== '',
);
async function requestDocument(): Promise<void> {
  busy.value = true;
  try {
    await api('POST', `/v1/onboardingRequests/${props.id}/documents`, {
      description: newDocDescription.value.trim(),
      mimeType: { id: newDocMime.value },
    });
    showRequestDoc.value = false;
    notify('The document has been requested.');
    await load();
  } catch (e) {
    notify(errorText(e), 'error');
  } finally {
    busy.value = false;
  }
}

async function saveAttributes(codes: string[] = attributes.value): Promise<boolean> {
  busy.value = true;
  try {
    const list = await api<IdentityAttribute[]>(
      'PUT',
      `/v1/onboardingRequests/${props.id}/identityAttributes`,
      codes.map((code) => ({ code })),
    );
    savedAttributes.value = (list ?? codes.map((code) => ({ code }))).map((a) => a.code);
    attributes.value = [...savedAttributes.value];
    notify('The identity attributes have been saved.');
    return true;
  } catch (e) {
    notify(errorText(e), 'error');
    return false;
  } finally {
    busy.value = false;
  }
}
function addAttributes(codes: string[]): void {
  attributes.value = [...attributes.value, ...codes.filter((c) => !attributes.value.includes(c))];
}
function removeAttribute(code: string): void {
  attributes.value = attributes.value.filter((c) => c !== code);
}

async function download(doc: RequestDocument): Promise<void> {
  try {
    await downloadDocument(props.id, doc.id);
  } catch (e) {
    notify(errorText(e), 'error');
  }
}
async function viewEidas(doc: RequestDocument): Promise<void> {
  try {
    eidasAttributes.value = await api<EidasAttribute[]>(
      'GET',
      `/v1/onboardingRequests/${props.id}/documents/${doc.id}/eidasAttributes`,
    );
    showEidas.value = true;
  } catch (e) {
    notify(errorText(e) || 'The eIDAS data could not be loaded. Please try again.', 'error');
  }
}

onMounted(async () => {
  await load();
  if (req.value) await loadAttributes();
  catalogue.value = await loadCatalogue();
  timer = window.setInterval(() => {
    if (status.value === 'EVALUATING') void load();
  }, 3000);
});
onBeforeUnmount(() => window.clearInterval(timer));
</script>

<template>
  <section v-if="notFound" class="card max-w-xl" data-testid="request-not-found">
    <h1 class="text-2xl font-semibold mb-2">Onboarding request not found</h1>
    <p>The onboarding request does not exist or has been deleted.</p>
    <RouterLink to="/onboarding/administration" class="text-blue-700 underline"
      >Back to the onboarding requests</RouterLink
    >
  </section>
  <p v-else-if="loadError" role="alert" class="field-error">{{ loadError }}</p>
  <p v-else-if="!req" class="text-slate-500" data-testid="loading">Loading...</p>
  <section v-else class="space-y-4" data-testid="request-detail">
    <div class="flex flex-wrap items-center gap-3">
      <h1 class="text-2xl font-semibold" data-testid="detail-title">{{ req.organization }}</h1>
      <div class="ml-auto flex flex-wrap gap-2">
        <button
          type="button"
          class="btn-primary"
          :disabled="!inReview || busy"
          data-testid="approve"
          @click="startApprove"
        >
          Approve
        </button>
        <button
          type="button"
          class="btn-danger"
          :disabled="!inReview || busy"
          data-testid="reject"
          @click="
            rejectionCause = '';
            showReject = true;
          "
        >
          Reject
        </button>
        <button
          type="button"
          class="btn-secondary"
          :disabled="!inReview || busy"
          data-testid="request-revision"
          @click="showRevision = true"
        >
          Request Revision
        </button>
        <button
          type="button"
          class="btn-danger"
          :disabled="!canDelete || busy"
          data-testid="delete-request"
          @click="showDelete = true"
        >
          Delete
        </button>
      </div>
    </div>

    <TabBar v-model="tab" :tabs="tabs" id-prefix="request" label="Onboarding request" />

    <div
      v-show="tab === 'recap'"
      id="request-panel-recap"
      role="tabpanel"
      aria-labelledby="request-tab-recap"
      class="space-y-4"
    >
      <dl class="card grid grid-cols-1 sm:grid-cols-2 gap-x-6 gap-y-2" data-testid="request-facts">
        <div>
          <dt class="label">Status</dt>
          <dd data-testid="detail-status">
            <StatusCell :status="status" :requested="additionalDocumentsRequested(req)" />
          </dd>
        </div>
        <div>
          <dt class="label">Organisation name</dt>
          <dd data-testid="detail-organization">{{ req.organization }}</dd>
        </div>
        <div>
          <dt class="label">Applicant email</dt>
          <dd data-testid="detail-applicant-email">{{ req.applicant?.email }}</dd>
        </div>
        <div>
          <dt class="label">Participant type</dt>
          <dd data-testid="detail-participant-type">
            {{ participantTypeLabel(req.participantType?.value) }}
          </dd>
        </div>
        <div>
          <dt class="label">Request date</dt>
          <dd data-testid="detail-request-date">{{ formatDate(req.creationTimestamp) }}</dd>
        </div>
        <div>
          <dt class="label">Last update date</dt>
          <dd data-testid="detail-last-update">{{ formatDate(req.lastStatusUpdateTimestamp) }}</dd>
        </div>
        <div>
          <dt class="label">Organisation contact email</dt>
          <dd data-testid="detail-contact-email">{{ req.contactEmail }}</dd>
        </div>
        <div>
          <dt class="label">Identity attributes</dt>
          <dd data-testid="recap-identity-attributes">
            {{ savedAttributes.length ? savedAttributes.join(', ') : 'None' }}
          </dd>
        </div>
      </dl>
      <section v-if="status === 'REJECTED'" class="card border-red-300" data-testid="rejection">
        <h2 class="text-lg font-semibold">Rejection cause</h2>
        <p class="plain-text" data-testid="rejection-cause">{{ req.rejectionCause }}</p>
        <p class="text-xs text-slate-500" data-testid="rejection-date">
          {{ formatDate(req.lastStatusUpdateTimestamp) }}
        </p>
      </section>
      <CommentsPanel :request-id="req.id" :comments="req.comments ?? []" :enabled="inReview" @added="load" />
    </div>

    <div
      v-show="tab === 'documents'"
      id="request-panel-documents"
      role="tabpanel"
      aria-labelledby="request-tab-documents"
      class="space-y-3"
    >
      <div class="flex gap-2">
        <button
          v-if="inReview && hasFault"
          type="button"
          class="btn-secondary"
          :disabled="busy"
          data-testid="retry-failed-rules"
          @click="retryFailed"
        >
          Retry Failed Rules
        </button>
        <button
          type="button"
          class="btn-secondary"
          :disabled="!inReview || busy"
          data-testid="request-document"
          @click="openRequestDoc"
        >
          Request document
        </button>
      </div>
      <ul class="card divide-y divide-slate-200" data-testid="documents">
        <li
          v-for="d in documents"
          :key="d.id"
          class="py-3"
          data-testid="document"
          :data-document-name="documentName(d)"
        >
          <div class="flex flex-wrap gap-3">
            <div class="flex-1 min-w-60">
              <p class="font-medium" data-testid="document-name">
                {{ documentName(d) }}<span v-if="d.mandatory"> (mandatory)</span>
              </p>
              <p class="text-sm plain-text" data-testid="document-description">{{ d.description }}</p>
              <p class="text-xs text-slate-500" data-testid="document-mime-type">
                {{ isEidasDocument(d) ? 'eIDAS document' : d.mimeType?.value }}
              </p>
              <p v-if="d.hasContent" class="text-sm">
                <span data-testid="document-filename">{{ d.filename }}</span>
                <span class="text-slate-500 ml-2" data-testid="document-upload-date">{{
                  formatDate(d.updateTimestamp)
                }}</span>
              </p>
              <template v-if="isRequestedSlot(d) && !d.hasContent">
                <p v-if="inReview" class="text-sm text-amber-800" data-testid="document-revision-hint">
                  Make sure to click the "Request Revision" button to allow the applicant to upload this
                  document.
                </p>
                <p v-else class="text-sm text-slate-600" data-testid="document-not-uploaded">
                  The applicant has not uploaded this document yet.
                </p>
              </template>
            </div>
            <div class="flex gap-2 items-start">
              <button
                v-if="d.hasContent && !isEidasDocument(d)"
                type="button"
                class="btn-secondary"
                :aria-label="'Download ' + documentName(d)"
                data-testid="document-download"
                @click="download(d)"
              >
                Download
              </button>
              <button
                v-if="isEidasDocument(d) && d.hasContent"
                type="button"
                class="btn-secondary"
                data-testid="eidas-view"
                @click="viewEidas(d)"
              >
                View eIDAS Data
              </button>
            </div>
          </div>
          <table v-if="(d.ruleExecutions ?? []).length" class="table mt-2" data-testid="rule-executions">
            <thead>
              <tr>
                <th scope="col">Rule</th>
                <th scope="col">Result</th>
                <th scope="col">Remarks</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(x, i) in d.ruleExecutions" :key="x.id || i" data-testid="rule-execution">
                <td>{{ x.name }}</td>
                <td data-testid="rule-execution-status">{{ x.status ? EXECUTION_LABELS[x.status] : '' }}</td>
                <td class="plain-text">{{ (x.remarks ?? []).map((r) => r.message).join('\n') }}</td>
              </tr>
            </tbody>
          </table>
        </li>
      </ul>
    </div>

    <div
      v-show="tab === 'attributes'"
      id="request-panel-attributes"
      role="tabpanel"
      aria-labelledby="request-tab-attributes"
      class="card space-y-3"
    >
      <div class="flex gap-2">
        <button
          type="button"
          class="btn-secondary"
          :disabled="!inReview || busy"
          data-testid="add-attribute"
          @click="showPicker = true"
        >
          Add Attribute
        </button>
        <button
          type="button"
          class="btn-primary"
          :disabled="!inReview || busy || !attributesDirty"
          data-testid="save-attributes"
          @click="saveAttributes()"
        >
          Save
        </button>
      </div>
      <p v-if="attributes.length === 0" class="text-sm text-slate-600" data-testid="no-attributes">
        No identity attributes are selected.
      </p>
      <ul data-testid="identity-attributes">
        <li
          v-for="c in attributes"
          :key="c"
          class="flex items-center gap-2 py-1"
          data-testid="identity-attribute"
        >
          <span>{{ c }}</span>
          <button
            v-if="inReview"
            type="button"
            class="text-red-700"
            :aria-label="'Remove ' + c"
            title="Remove"
            data-testid="remove-attribute"
            @click="removeAttribute(c)"
          >
            <svg
              aria-hidden="true"
              width="16"
              height="16"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="2"
            >
              <path d="M3 6h18M8 6V4h8v2M6 6l1 14h10l1-14" />
            </svg>
          </button>
        </li>
      </ul>
    </div>

    <ConfirmDialog
      v-model:visible="showApprove"
      header="Approve onboarding request"
      text="Do you want to approve this onboarding request?"
      confirm-label="Approve"
      :busy="busy"
      testid="approve-dialog"
      @confirm="approve"
    />
    <AppDialog
      v-model:visible="showNoAttributes"
      header="No identity attributes"
      testid="no-attributes-dialog"
    >
      <p>
        The participant will be onboarded without identity attributes. Add at least one identity attribute
        before approving.
      </p>
      <template #footer>
        <button
          type="button"
          class="btn-secondary"
          data-testid="dialog-close"
          @click="showNoAttributes = false"
        >
          Close
        </button>
      </template>
    </AppDialog>
    <ConfirmDialog
      v-model:visible="showInvalidAttributes"
      header="Identity attributes no longer valid"
      :text="invalidText"
      confirm-label="Continue"
      :busy="busy"
      testid="invalid-attributes-dialog"
      @confirm="continueWithoutInvalid"
    />
    <AppDialog v-model:visible="showReject" header="Reject onboarding request" testid="reject-dialog">
      <label for="rejection-cause" class="label">Rejection cause</label>
      <textarea
        id="rejection-cause"
        v-model="rejectionCause"
        class="input"
        rows="4"
        maxlength="300"
        data-testid="rejection-cause-input"
      ></textarea>
      <p v-if="causeError && rejectionCause.length > 0" class="field-error">{{ causeError }}</p>
      <template #footer>
        <button type="button" class="btn-secondary" data-testid="dialog-cancel" @click="showReject = false">
          Cancel
        </button>
        <button
          type="button"
          class="btn-danger"
          :disabled="!!causeError || busy"
          data-testid="dialog-confirm"
          @click="reject"
        >
          Reject
        </button>
      </template>
    </AppDialog>
    <ConfirmDialog
      v-model:visible="showRevision"
      header="Request revision"
      text="Do you want to request a revision of this onboarding request? The applicant will be able to change it again."
      confirm-label="Request Revision"
      :busy="busy"
      testid="revision-dialog"
      @confirm="requestRevision"
    />
    <ConfirmDialog
      v-model:visible="showDelete"
      header="Delete onboarding request"
      :text="deleteText"
      confirm-label="Delete"
      danger
      :busy="busy"
      testid="delete-dialog"
      @confirm="remove"
    />
    <AppDialog v-model:visible="showRequestDoc" header="Request document" testid="request-document-dialog">
      <div class="space-y-3">
        <div>
          <label for="new-doc-description" class="label">Description</label>
          <input
            id="new-doc-description"
            v-model="newDocDescription"
            class="input"
            type="text"
            maxlength="255"
            data-testid="request-document-description"
          />
        </div>
        <div>
          <label for="new-doc-mime" class="label">MIME type</label>
          <select
            id="new-doc-mime"
            v-model="newDocMime"
            class="input"
            data-testid="request-document-mime-type"
          >
            <option value="" disabled>Select a MIME type</option>
            <option v-for="m in mimeTypes" :key="m.id" :value="m.id">{{ m.value }}</option>
          </select>
        </div>
        <p class="text-sm text-amber-800">
          Make sure to click the "Request Revision" button to allow the applicant to upload this document.
        </p>
      </div>
      <template #footer>
        <button
          type="button"
          class="btn-secondary"
          data-testid="dialog-cancel"
          @click="showRequestDoc = false"
        >
          Cancel
        </button>
        <button
          type="button"
          class="btn-primary"
          :disabled="!requestDocValid || busy"
          data-testid="dialog-confirm"
          @click="requestDocument"
        >
          Request document
        </button>
      </template>
    </AppDialog>
    <AttributePicker
      v-model:visible="showPicker"
      :catalogue="catalogue"
      :present="attributes"
      @add="addAttributes"
    />
    <EidasDialog v-model:visible="showEidas" header="eIDAS data" :attributes="eidasAttributes" />
  </section>
</template>
