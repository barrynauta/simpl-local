<script setup lang="ts">
import Button from 'primevue/button';
import InputText from 'primevue/inputtext';
import Textarea from 'primevue/textarea';
import { computed, reactive, ref, watch } from 'vue';
import { useI18n } from 'vue-i18n';
import { useRouter } from 'vue-router';
import ErrorBanner from '../components/ErrorBanner.vue';
import { formErrorMessage, type UiMessage } from '../api/messages';
import { createSchema, RESOURCE_TYPES, type SchemaType } from '../api/schemas';
import { useNotifications } from '../stores/notifications';

const NAME_PATTERN = /^[A-Z][a-zA-Z0-9]{2,63}$/;

const { t } = useI18n();
const router = useRouter();
const notifications = useNotifications();

const form = reactive({
  name: '',
  title: '',
  description: '',
  schemaType: 'RESOURCE' as SchemaType,
  resourceType: '',
});
const file = ref<File | null>(null);
const attempted = ref(false);
const submitting = ref(false);
const apiError = ref<UiMessage | null>(null);

// D34: SEARCH clears and disables the resource type.
watch(
  () => form.schemaType,
  (type) => {
    if (type === 'SEARCH') {
      form.resourceType = '';
    }
  },
);

const errors = computed(() => {
  const found: Record<string, string> = {};
  if (!form.name.trim()) {
    found.name = t('validation.required');
  } else if (!NAME_PATTERN.test(form.name)) {
    found.name = t('validation.namePattern');
  }
  if (!form.title.trim()) {
    found.title = t('validation.required');
  }
  if (!form.description.trim()) {
    found.description = t('validation.required');
  }
  if (form.schemaType === 'RESOURCE' && !form.resourceType) {
    found.resourceType = t('validation.required');
  }
  if (!file.value) {
    found.file = t('validation.required');
  } else if (!file.value.name.toLowerCase().endsWith('.ttl')) {
    found.file = t('validation.fileType');
  }
  return found;
});
const valid = computed(() => Object.keys(errors.value).length === 0);

function onFile(event: Event): void {
  const input = event.target as HTMLInputElement;
  file.value = input.files && input.files.length > 0 ? input.files[0] : null;
}

async function submit(): Promise<void> {
  attempted.value = true;
  if (!valid.value || !file.value) {
    return;
  }
  submitting.value = true;
  apiError.value = null;
  try {
    const result = await createSchema({
      name: form.name,
      title: form.title,
      description: form.description,
      schemaType: form.schemaType,
      resourceType: form.schemaType === 'RESOURCE' ? form.resourceType : undefined,
      file: file.value,
    });
    notifications.push(
      'success',
      t('revoke.successSummary'),
      t('create.success', { name: result.schemaName }),
    );
    const warnings = result.validationWarnings?.length ?? 0;
    if (warnings > 0) {
      notifications.push('warn', t('revoke.successSummary'), t('create.warnings', { count: warnings }));
    }
    await router.push({ name: 'list' });
  } catch (error) {
    apiError.value = formErrorMessage(error, 'create');
  } finally {
    submitting.value = false;
  }
}
</script>

<template>
  <section class="max-w-2xl">
    <h1 class="mb-4 text-2xl font-semibold">{{ t('create.heading') }}</h1>
    <ErrorBanner v-if="apiError" class="mb-4" :message="apiError" />
    <form class="flex flex-col gap-4" novalidate data-testid="create-form" @submit.prevent="submit">
      <label class="flex flex-col gap-1">
        {{ t('create.name') }}
        <InputText v-model="form.name" data-testid="name" />
        <small v-if="attempted && errors.name" class="text-red-700" data-testid="error-name">{{
          errors.name
        }}</small>
      </label>
      <label class="flex flex-col gap-1">
        {{ t('create.title') }}
        <InputText v-model="form.title" data-testid="title" />
        <small v-if="attempted && errors.title" class="text-red-700" data-testid="error-title">{{
          errors.title
        }}</small>
      </label>
      <label class="flex flex-col gap-1">
        {{ t('create.description') }}
        <Textarea v-model="form.description" rows="3" data-testid="description" />
        <small v-if="attempted && errors.description" class="text-red-700" data-testid="error-description">{{
          errors.description
        }}</small>
      </label>
      <label class="flex flex-col gap-1">
        {{ t('create.schemaType') }}
        <select v-model="form.schemaType" class="rounded border px-2 py-1" data-testid="schemaType">
          <option value="RESOURCE">RESOURCE</option>
          <option value="SEARCH">SEARCH</option>
        </select>
      </label>
      <label class="flex flex-col gap-1">
        {{ t('create.resourceType') }}
        <select
          v-model="form.resourceType"
          class="rounded border px-2 py-1"
          data-testid="resourceType"
          :disabled="form.schemaType === 'SEARCH'"
        >
          <option value="">{{ t('create.selectResourceType') }}</option>
          <option v-for="type in RESOURCE_TYPES" :key="type" :value="type">{{ type }}</option>
        </select>
        <small
          v-if="attempted && errors.resourceType"
          class="text-red-700"
          data-testid="error-resourceType"
          >{{ errors.resourceType }}</small
        >
      </label>
      <label class="flex flex-col gap-1">
        {{ t('create.file') }}
        <input type="file" accept=".ttl,text/turtle" data-testid="file" @change="onFile" />
        <small v-if="attempted && errors.file" class="text-red-700" data-testid="error-file">{{
          errors.file
        }}</small>
      </label>
      <div class="flex gap-2">
        <Button
          type="submit"
          data-testid="submit"
          :label="t('create.submit')"
          :loading="submitting"
          :disabled="submitting || (attempted && !valid)"
        />
        <Button
          type="button"
          severity="secondary"
          data-testid="cancel"
          :label="t('create.cancel')"
          @click="router.push({ name: 'list' })"
        />
      </div>
    </form>
  </section>
</template>
