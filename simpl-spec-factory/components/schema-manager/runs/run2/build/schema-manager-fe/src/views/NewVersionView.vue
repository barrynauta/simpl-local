<script setup lang="ts">
import Button from 'primevue/button';
import Textarea from 'primevue/textarea';
import { computed, ref } from 'vue';
import { useI18n } from 'vue-i18n';
import { useRoute, useRouter } from 'vue-router';
import ErrorBanner from '../components/ErrorBanner.vue';
import { formErrorMessage, type UiMessage } from '../api/messages';
import { createVersion, type SchemaType } from '../api/schemas';
import { useNotifications } from '../stores/notifications';

const props = defineProps<{ name: string }>();
const { t } = useI18n();
const route = useRoute();
const router = useRouter();
const notifications = useNotifications();

// D14: the schema type comes from the schema being viewed; there is no selection box.
const schemaType = computed<SchemaType>(() => (route.query.schemaType === 'SEARCH' ? 'SEARCH' : 'RESOURCE'));
const changelog = ref('');
const file = ref<File | null>(null);
const attempted = ref(false);
const submitting = ref(false);
const apiError = ref<UiMessage | null>(null);

const errors = computed(() => {
  const found: Record<string, string> = {};
  if (!changelog.value.trim()) {
    found.changelog = t('validation.required');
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

function backToSchema(): Promise<unknown> {
  return router.push({
    name: 'detail',
    params: { name: props.name },
    query: { schemaType: schemaType.value },
  });
}

async function submit(): Promise<void> {
  attempted.value = true;
  if (!valid.value || !file.value) {
    return;
  }
  submitting.value = true;
  apiError.value = null;
  try {
    const result = await createVersion(props.name, {
      schemaType: schemaType.value,
      changelog: changelog.value,
      file: file.value,
    });
    notifications.push(
      'success',
      t('revoke.successSummary'),
      t('version.success', { name: props.name, version: result.version }),
    );
    await backToSchema();
  } catch (error) {
    apiError.value = formErrorMessage(error, 'version');
  } finally {
    submitting.value = false;
  }
}
</script>

<template>
  <section class="max-w-2xl">
    <h1 class="mb-4 text-2xl font-semibold">{{ t('version.heading', { name }) }}</h1>
    <ErrorBanner v-if="apiError" class="mb-4" :message="apiError" />
    <form class="flex flex-col gap-4" novalidate data-testid="version-form" @submit.prevent="submit">
      <label class="flex flex-col gap-1">
        {{ t('version.changelog') }}
        <Textarea v-model="changelog" rows="3" data-testid="changelog" />
        <small v-if="attempted && errors.changelog" class="text-red-700" data-testid="error-changelog">{{
          errors.changelog
        }}</small>
      </label>
      <label class="flex flex-col gap-1">
        {{ t('version.file') }}
        <input type="file" accept=".ttl,text/turtle" data-testid="file" @change="onFile" />
        <small v-if="attempted && errors.file" class="text-red-700" data-testid="error-file">{{
          errors.file
        }}</small>
      </label>
      <div class="flex gap-2">
        <Button
          type="submit"
          data-testid="submit"
          :label="t('version.submit')"
          :loading="submitting"
          :disabled="submitting || (attempted && !valid)"
        />
        <Button
          type="button"
          severity="secondary"
          data-testid="cancel"
          :label="t('version.cancel')"
          @click="backToSchema"
        />
      </div>
    </form>
  </section>
</template>
