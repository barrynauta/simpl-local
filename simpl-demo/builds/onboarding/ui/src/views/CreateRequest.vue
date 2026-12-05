<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { api, ApiError, errorText } from '../lib/api';
import { forceRefresh, hasNoRole } from '../lib/auth';
import { DOCUMENT_TYPE_LABELS, PARTICIPANT_TYPES, participantTypeLabel } from '../lib/labels';
import { deny, notify } from '../lib/ui';
import type { OnboardingRequest, Template } from '../lib/types';

const router = useRouter();
const loading = ref(true);
const loadFailed = ref(false);
const templates = ref<Template[]>([]);
/** A user with no role may not read the templates (403); all participant types are offered then, without preview. */
const templatesUnknown = ref(false);
const organization = ref('');
const contactEmail = ref('');
const participantType = ref('');
const touched = ref({ organization: false, contactEmail: false, participantType: false });
const busy = ref(false);
const orgServerError = ref('');
const formError = ref('');

const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

const types = computed(() =>
  templatesUnknown.value
    ? PARTICIPANT_TYPES
    : PARTICIPANT_TYPES.filter((t) => templates.value.some((x) => x.participantType?.value === t)),
);
const selected = computed(() =>
  templates.value.find((t) => t.participantType?.value === participantType.value),
);

const orgError = computed(() => {
  const v = organization.value.trim();
  if (!v) return 'Organisation name is required.';
  if (v.length > 255) return 'Organisation name must be at most 255 characters.';
  return '';
});
const emailError = computed(() => {
  const v = contactEmail.value.trim();
  if (!v) return 'Organisation contact email is required.';
  if (v.length > 255 || !EMAIL.test(v)) return 'Enter a valid email address.';
  return '';
});
const typeError = computed(() => (participantType.value ? '' : 'Participant type is required.'));
const templateMissing = computed(
  () => !templatesUnknown.value && participantType.value !== '' && (!selected.value || loadFailed.value),
);
const valid = computed(
  () => !orgError.value && !emailError.value && !typeError.value && !templateMissing.value,
);

onMounted(async () => {
  try {
    templates.value = await api<Template[]>('GET', '/v1/onboardingProcedureTemplates');
  } catch (e) {
    if (e instanceof ApiError && e.status === 403) {
      if (hasNoRole()) templatesUnknown.value = true;
      else deny(router.currentRoute.value.fullPath);
      return;
    }
    loadFailed.value = true;
    formError.value = errorText(e);
  } finally {
    loading.value = false;
  }
});

async function submit(): Promise<void> {
  touched.value = { organization: true, contactEmail: true, participantType: true };
  if (!valid.value) return;
  busy.value = true;
  orgServerError.value = '';
  formError.value = '';
  try {
    const created = await api<OnboardingRequest>('POST', '/tier1/v2/onboardingRequests', {
      organization: organization.value.trim(),
      contactEmail: contactEmail.value.trim(),
      participantType: { value: participantType.value },
    });
    await forceRefresh();
    notify('The onboarding request has been created.');
    await router.push('/onboarding/application/onboarding-requests/' + created.id);
  } catch (e) {
    if (e instanceof ApiError && e.status === 409 && e.problem.type?.endsWith('duplicateResource')) {
      orgServerError.value = errorText(e);
    } else {
      formError.value = errorText(e);
    }
  } finally {
    busy.value = false;
  }
}
</script>

<template>
  <section class="max-w-2xl">
    <h1 class="text-2xl font-semibold mb-4">Create onboarding request</h1>
    <p v-if="loading" class="text-slate-500" data-testid="loading">Loading...</p>
    <p
      v-else-if="!loadFailed && !templatesUnknown && templates.length === 0"
      class="card"
      data-testid="not-configured"
    >
      The onboarding application has not been configured yet. Please try again later
    </p>
    <form v-else class="card space-y-4" novalidate data-testid="create-form" @submit.prevent="submit">
      <p class="text-sm text-slate-600">Fields marked with * are required.</p>
      <div>
        <label for="organization" class="label">Organisation name *</label>
        <input
          id="organization"
          v-model="organization"
          class="input"
          type="text"
          maxlength="300"
          required
          aria-required="true"
          data-testid="organization"
          @blur="touched.organization = true"
        />
        <p v-if="touched.organization && orgError" class="field-error" data-testid="organization-error">
          {{ orgError }}
        </p>
        <p v-if="orgServerError" class="field-error" role="alert" data-testid="organization-duplicate">
          {{ orgServerError }}
        </p>
      </div>
      <div>
        <div class="flex items-center gap-1">
          <label for="contact-email" class="label">Organisation contact email *</label>
          <span class="group relative mb-1">
            <button
              type="button"
              class="rounded-full bg-slate-200 px-1.5 text-xs"
              aria-label="Help about the contact email"
              aria-describedby="contact-email-tip"
              data-testid="contact-email-tooltip-trigger"
            >
              ?
            </button>
            <span
              id="contact-email-tip"
              role="tooltip"
              class="invisible group-hover:visible group-focus-within:visible absolute left-6 top-0 z-10 w-72 rounded bg-slate-800 px-2 py-1 text-xs text-white"
              data-testid="contact-email-tooltip"
              >This email will be used to contact your organisation once onboarded, and can differ from your
              own account email.</span
            >
          </span>
        </div>
        <input
          id="contact-email"
          v-model="contactEmail"
          class="input"
          type="email"
          maxlength="300"
          required
          aria-required="true"
          data-testid="contact-email"
          @blur="touched.contactEmail = true"
        />
        <p v-if="touched.contactEmail && emailError" class="field-error" data-testid="contact-email-error">
          {{ emailError }}
        </p>
      </div>
      <div>
        <label for="participant-type" class="label">Participant type *</label>
        <select
          id="participant-type"
          v-model="participantType"
          class="input"
          required
          aria-required="true"
          data-testid="participant-type"
          @blur="touched.participantType = true"
        >
          <option value="" disabled>Select a participant type</option>
          <option v-for="t in types" :key="t" :value="t">{{ participantTypeLabel(t) }}</option>
        </select>
        <p v-if="touched.participantType && typeError" class="field-error">{{ typeError }}</p>
      </div>
      <p v-if="templateMissing" class="field-error" role="alert" data-testid="no-template">
        No onboarding procedure is defined for the selected participant type at the moment
      </p>
      <div
        v-else-if="selected"
        class="rounded border border-slate-200 bg-slate-50 p-3"
        data-testid="template-preview"
      >
        <template v-if="selected.applicationInstructions">
          <h2 class="font-semibold">Application instructions</h2>
          <p class="plain-text text-sm mb-2" data-testid="preview-instructions">
            {{ selected.applicationInstructions }}
          </p>
        </template>
        <h2 class="font-semibold">Documents to provide</h2>
        <ul class="text-sm list-disc ml-5">
          <li v-for="d in selected.documentTemplates" :key="d.id">
            <span class="font-medium">{{ d.name }}</span>
            <span v-if="d.mandatory"> (mandatory)</span>: {{ d.description }}
            <span class="text-slate-500"
              >[{{ d.type === 'EIDAS' ? DOCUMENT_TYPE_LABELS.EIDAS : d.mimeType?.value }}]</span
            >
          </li>
        </ul>
      </div>
      <p v-if="formError" class="field-error" role="alert" data-testid="form-error">{{ formError }}</p>
      <button type="submit" class="btn-primary" :disabled="!valid || busy" data-testid="create-submit">
        Submit
      </button>
    </form>
  </section>
</template>
