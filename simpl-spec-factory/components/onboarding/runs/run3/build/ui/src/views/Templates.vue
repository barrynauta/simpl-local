<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { api, ApiError, errorText } from '../lib/api';
import { config } from '../lib/config';
import { loadCatalogue } from '../lib/catalogue';
import { allManagedMimeTypes } from '../lib/mimeTypes';
import { PARTICIPANT_TYPE_LABELS, PARTICIPANT_TYPES } from '../lib/labels';
import { deny } from '../lib/ui';
import TabBar from '../components/TabBar.vue';
import TemplatePanel from '../components/TemplatePanel.vue';
import type { EidasAttribute, MimeType, Ref, Template } from '../lib/types';

const props = defineProps<{ templateId?: string }>();
const router = useRouter();
const types = ref<Ref[]>([]);
const templates = ref<Template[]>([]);
const mimeTypes = ref<MimeType[]>([]);
const eidasAttributes = ref<EidasAttribute[]>([]);
const catalogue = ref<string[] | null>(null);
const active = ref('CONSUMER');
const loading = ref(true);
const error = ref('');
const version = ref(0);

const tabs = computed(() =>
  PARTICIPANT_TYPES.map((t) => ({ key: t, label: PARTICIPANT_TYPE_LABELS[t] ?? t })),
);
const activeType = computed<Ref>(
  () => types.value.find((t) => t.value === active.value) ?? { id: '', value: active.value },
);
const activeTemplate = computed(() => templates.value.find((t) => t.participantType?.value === active.value));

async function loadTemplates(): Promise<void> {
  templates.value = await api<Template[]>('GET', '/v1/onboardingProcedureTemplates');
  version.value++;
}

onMounted(async () => {
  try {
    const [pt] = await Promise.all([api<Ref[]>('GET', '/v1/participantTypes'), loadTemplates()]);
    types.value = pt;
    if (props.templateId) {
      const t = templates.value.find((x) => x.id === props.templateId);
      if (t?.participantType?.value) active.value = t.participantType.value;
    }
    mimeTypes.value = await allManagedMimeTypes();
    if (config.eidasEnabled) {
      try {
        eidasAttributes.value = await api<EidasAttribute[]>('GET', '/v1/eidasAttributes');
      } catch {
        eidasAttributes.value = [];
      }
    }
    catalogue.value = await loadCatalogue();
  } catch (e) {
    if (e instanceof ApiError && e.status === 403) deny(router.currentRoute.value.fullPath);
    else error.value = errorText(e);
  } finally {
    loading.value = false;
  }
});

async function reload(): Promise<void> {
  try {
    await loadTemplates();
  } catch (e) {
    error.value = errorText(e);
  }
}
</script>

<template>
  <section>
    <h1 class="text-2xl font-semibold mb-4">Onboarding procedure templates</h1>
    <p v-if="error" role="alert" class="field-error mb-3">{{ error }}</p>
    <p v-if="loading" class="text-slate-500" data-testid="loading">Loading...</p>
    <template v-else>
      <TabBar v-model="active" :tabs="tabs" id-prefix="participant" label="Participant types" />
      <div :id="'participant-panel-' + active" role="tabpanel" :aria-labelledby="'participant-tab-' + active">
        <TemplatePanel
          :key="active + ':' + (activeTemplate?.id ?? 'none') + ':' + version"
          :participant-type="activeType"
          :template="activeTemplate"
          :mime-types="mimeTypes"
          :eidas-attributes="eidasAttributes"
          :catalogue="catalogue"
          @saved="reload"
        />
      </div>
    </template>
  </section>
</template>
