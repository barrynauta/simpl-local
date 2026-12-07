<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { api, ApiError, errorText } from '../lib/api';
import { isEidasSession } from '../lib/auth';
import {
  additionalDocumentsRequested,
  documentName,
  expirationDate,
  formatDate,
  isEidasDocument,
  isRequestedSlot,
  participantTypeLabel,
} from '../lib/labels';
import { downloadDocument, MAX_DOCUMENT_BYTES, readBase64 } from '../lib/files';
import { deny, notify } from '../lib/ui';
import StatusCell from '../components/StatusCell.vue';
import CommentsPanel from '../components/CommentsPanel.vue';
import ConfirmDialog from '../components/ConfirmDialog.vue';
import EidasDialog from '../components/EidasDialog.vue';
import type { EidasAttribute, OnboardingRequest, RequestDocument } from '../lib/types';

const props = defineProps<{ id: string }>();
const router = useRouter();
const req = ref<OnboardingRequest | null>(null);
const loadError = ref('');
const showSubmit = ref(false);
const showDelete = ref(false);
const busy = ref(false);
const uploadErrors = ref<Record<string, string>>({});
const eidasAttributes = ref<EidasAttribute[]>([]);
const showEidas = ref(false);
const eidasErrors = ref<Record<string, string>>({});
let timer: number | undefined;

const status = computed(() => req.value?.status?.value);
const inProgress = computed(() => status.value === 'IN_PROGRESS');
const documents = computed(() => req.value?.documents ?? []);
const mandatoryComplete = computed(() => documents.value.every((d) => !d.mandatory || d.hasContent));
const canDelete = computed(
  () => status.value === 'IN_PROGRESS' || status.value === 'EVALUATING' || status.value === 'IN_REVIEW',
);

async function load(): Promise<void> {
  try {
    req.value = await api<OnboardingRequest>('GET', `/v1/onboardingRequests/${props.id}`);
    loadError.value = '';
  } catch (e) {
    if (e instanceof ApiError && (e.status === 404 || e.status === 403 || e.status === 400)) {
      deny(router.currentRoute.value.fullPath);
      return;
    }
    loadError.value = errorText(e);
  }
}

function poll(): void {
  window.clearInterval(timer);
  timer = window.setInterval(() => {
    if (status.value === 'EVALUATING') void load();
  }, 3000);
}

async function submit(): Promise<void> {
  busy.value = true;
  try {
    req.value = await api<OnboardingRequest>('POST', `/v1/onboardingRequests/${props.id}/submit`);
    showSubmit.value = false;
    notify('The onboarding request has been submitted.');
  } catch (e) {
    showSubmit.value = false;
    notify(errorText(e), 'error');
  } finally {
    busy.value = false;
  }
}

async function remove(): Promise<void> {
  busy.value = true;
  try {
    await api('DELETE', `/v1/onboardingRequests/${props.id}`);
    showDelete.value = false;
    notify('The onboarding request has been deleted.');
    await router.push('/onboarding/application/onboarding-requests');
  } catch (e) {
    showDelete.value = false;
    notify(errorText(e), 'error');
  } finally {
    busy.value = false;
  }
}

const UPLOAD_ERROR = 'Error uploading file, try again';

async function upload(doc: RequestDocument, ev: Event): Promise<void> {
  const input = ev.target as HTMLInputElement;
  const file = input.files?.[0];
  input.value = '';
  if (!file) return;
  uploadErrors.value = { ...uploadErrors.value, [doc.id]: '' };
  const expected = doc.mimeType?.value;
  if (
    (expected && file.type && file.type !== expected) ||
    file.size > MAX_DOCUMENT_BYTES ||
    file.size === 0
  ) {
    uploadErrors.value = { ...uploadErrors.value, [doc.id]: UPLOAD_ERROR };
    return;
  }
  try {
    const content = await readBase64(file);
    await api('PATCH', `/v1/onboardingRequests/${props.id}/documents`, {
      id: doc.id,
      filename: file.name.substring(0, 255),
      content,
    });
    await load();
    notify('The document has been uploaded.');
  } catch {
    uploadErrors.value = { ...uploadErrors.value, [doc.id]: UPLOAD_ERROR };
  }
}

async function removeContent(doc: RequestDocument): Promise<void> {
  try {
    await api('DELETE', `/v1/onboardingRequests/${props.id}/documents/${doc.id}`);
    await load();
  } catch (e) {
    notify(errorText(e), 'error');
  }
}

async function download(doc: RequestDocument): Promise<void> {
  try {
    await downloadDocument(props.id, doc.id);
  } catch (e) {
    notify(errorText(e), 'error');
  }
}

async function retrieveEidas(doc: RequestDocument): Promise<void> {
  eidasErrors.value = { ...eidasErrors.value, [doc.id]: '' };
  try {
    await api('POST', `/v1/onboardingRequests/${props.id}/documents/${doc.id}/eidasAttributes`);
    await load();
    notify('The eIDAS data has been retrieved.');
  } catch (e) {
    const text =
      e instanceof ApiError && e.problem.detail
        ? e.problem.detail
        : 'The eIDAS data could not be retrieved. Please try again.';
    eidasErrors.value = { ...eidasErrors.value, [doc.id]: text };
  }
}

async function viewEidas(doc: RequestDocument): Promise<void> {
  eidasErrors.value = { ...eidasErrors.value, [doc.id]: '' };
  try {
    eidasAttributes.value = await api<EidasAttribute[]>(
      'GET',
      `/v1/onboardingRequests/${props.id}/documents/${doc.id}/eidasAttributes`,
    );
    showEidas.value = true;
  } catch (e) {
    const text =
      e instanceof ApiError && e.problem.detail
        ? e.problem.detail
        : 'The eIDAS data could not be loaded. Please try again.';
    eidasErrors.value = { ...eidasErrors.value, [doc.id]: text };
  }
}

const deleteText = computed(
  () =>
    `You are about to delete this onboarding request for the organisation ${req.value?.organization ?? ''}. The onboarding request and all the linked documents will be deleted. Do you wish to proceed?`,
);

onMounted(async () => {
  await load();
  poll();
});
onBeforeUnmount(() => window.clearInterval(timer));
</script>

<template>
  <p v-if="loadError" role="alert" class="field-error">{{ loadError }}</p>
  <p v-else-if="!req" class="text-slate-500" data-testid="loading">Loading...</p>
  <section v-else class="space-y-4" data-testid="request-detail">
    <div class="flex flex-wrap items-center gap-3">
      <h1 class="text-2xl font-semibold" data-testid="detail-title">{{ req.organization }}</h1>
      <div class="ml-auto flex gap-2">
        <button
          type="button"
          class="btn-primary"
          :disabled="!inProgress || !mandatoryComplete"
          data-testid="submit-request"
          @click="showSubmit = true"
        >
          Submit
        </button>
        <button
          type="button"
          class="btn-danger"
          :disabled="!canDelete"
          data-testid="delete-request"
          @click="showDelete = true"
        >
          Delete
        </button>
      </div>
    </div>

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
        <dt class="label">Participant type</dt>
        <dd data-testid="detail-participant-type">{{ participantTypeLabel(req.participantType?.value) }}</dd>
      </div>
      <div>
        <dt class="label">Organisation contact email</dt>
        <dd data-testid="detail-contact-email">{{ req.contactEmail }}</dd>
      </div>
      <div>
        <dt class="label">Request date</dt>
        <dd data-testid="detail-request-date">{{ formatDate(req.creationTimestamp) }}</dd>
      </div>
      <div>
        <dt class="label">Last update date</dt>
        <dd data-testid="detail-last-update">{{ formatDate(req.lastStatusUpdateTimestamp) }}</dd>
      </div>
      <div v-if="inProgress">
        <dt class="label">Expiration date</dt>
        <dd data-testid="detail-expiration">{{ expirationDate(req) }}</dd>
        <dd class="text-xs text-slate-500">
          Submit the request to the governance authority before this date to start the review.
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

    <section v-if="req.onboardingTemplate?.applicationInstructions" class="card" data-testid="instructions">
      <h2 class="text-lg font-semibold">Application instructions</h2>
      <p class="plain-text">{{ req.onboardingTemplate.applicationInstructions }}</p>
    </section>

    <section class="card" data-testid="documents">
      <h2 id="documents-heading" class="text-lg font-semibold mb-2">Documents</h2>
      <ul class="divide-y divide-slate-200">
        <li
          v-for="d in documents"
          :key="d.id"
          class="py-3"
          data-testid="document"
          :data-document-name="documentName(d)"
        >
          <div class="flex flex-wrap items-start gap-3">
            <div class="flex-1 min-w-60">
              <p class="font-medium" data-testid="document-name">
                {{ documentName(d) }}<span v-if="d.mandatory" class="text-red-700" title="Mandatory"> *</span>
                <span v-if="d.mandatory" class="sr-only"> (mandatory)</span>
              </p>
              <p class="text-sm plain-text" data-testid="document-description">{{ d.description }}</p>
              <p class="text-xs text-slate-500" data-testid="document-mime-type">
                {{ isEidasDocument(d) ? 'eIDAS document' : d.mimeType?.value }}
              </p>
              <p v-if="d.hasContent" class="text-sm" data-testid="document-file">
                <span data-testid="document-filename">{{ d.filename }}</span>
                <span class="text-slate-500 ml-2" data-testid="document-upload-date">{{
                  formatDate(d.updateTimestamp)
                }}</span>
              </p>
              <p
                v-if="isRequestedSlot(d) && !d.hasContent && status === 'IN_REVIEW'"
                class="text-sm text-amber-800"
                data-testid="document-wait-review"
              >
                You will be able to upload this document only after the review has been completed.
              </p>
            </div>
            <div class="flex flex-wrap gap-2 items-center">
              <template v-if="isEidasDocument(d)">
                <button
                  v-if="isEidasSession()"
                  type="button"
                  class="btn-primary"
                  :disabled="!inProgress"
                  data-testid="eidas-retrieve"
                  @click="retrieveEidas(d)"
                >
                  Retrieve My eIDAS Data
                </button>
                <button
                  v-if="d.hasContent"
                  type="button"
                  class="btn-secondary"
                  data-testid="eidas-view"
                  @click="viewEidas(d)"
                >
                  View My eIDAS Data
                </button>
              </template>
              <template v-else-if="inProgress">
                <label class="btn-secondary cursor-pointer" :data-testid="'upload-label'">
                  <span>{{ d.hasContent ? 'Replace' : 'Upload' }}</span>
                  <span class="sr-only"> {{ documentName(d) }}</span>
                  <input
                    type="file"
                    class="sr-only"
                    :accept="d.mimeType?.value"
                    :aria-label="'Upload ' + documentName(d)"
                    data-testid="document-upload"
                    @change="upload(d, $event)"
                  />
                </label>
                <button
                  v-if="d.hasContent"
                  type="button"
                  class="btn-secondary"
                  :aria-label="'Remove ' + documentName(d)"
                  data-testid="document-remove"
                  @click="removeContent(d)"
                >
                  Remove
                </button>
              </template>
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
            </div>
          </div>
          <p
            v-if="isEidasDocument(d) && !isEidasSession()"
            class="text-sm text-slate-600 mt-1"
            data-testid="eidas-only-note"
          >
            Only users authenticated via eIDAS can upload this document.
          </p>
          <p v-if="uploadErrors[d.id]" class="field-error" role="alert" data-testid="upload-error">
            {{ uploadErrors[d.id] }}
          </p>
          <p v-if="eidasErrors[d.id]" class="field-error" role="alert" data-testid="eidas-error">
            {{ eidasErrors[d.id] }}
          </p>
        </li>
      </ul>
    </section>

    <CommentsPanel :request-id="req.id" :comments="req.comments ?? []" :enabled="inProgress" @added="load" />

    <ConfirmDialog
      v-model:visible="showSubmit"
      header="Submit onboarding request"
      text="Do you want to submit this onboarding request for review?"
      confirm-label="Submit"
      :busy="busy"
      testid="submit-dialog"
      @confirm="submit"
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
    <EidasDialog v-model:visible="showEidas" header="My eIDAS data" :attributes="eidasAttributes" />
  </section>
</template>
