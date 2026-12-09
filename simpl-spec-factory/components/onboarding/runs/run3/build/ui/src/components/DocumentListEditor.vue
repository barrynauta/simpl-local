<script setup lang="ts">
import { computed, ref } from 'vue';
import { DOCUMENT_TYPE_LABELS } from '../lib/labels';
import { config } from '../lib/config';
import type { MimeType } from '../lib/types';
import { docErrors, nextKey, type DocDraft } from '../lib/documents';

const props = defineProps<{ mimeTypes: MimeType[]; referenced: Set<string>; savedHasEidas: boolean }>();
const docs = defineModel<DocDraft[]>({ required: true });
const showMenu = ref(false);
const blocked = ref<Record<number, string>>({});

const jsonMime = computed(() => props.mimeTypes.find((m) => m.value === 'application/json')?.id ?? '');

function add(type: 'UPLOAD' | 'EIDAS'): void {
  showMenu.value = false;
  if (type === 'EIDAS') {
    docs.value.push({
      key: nextKey(),
      name: 'eIDAS Document',
      description: 'eIDAS Document. Upload your eID identity',
      mandatory: false,
      mimeTypeId: jsonMime.value,
      type: 'EIDAS',
    });
  } else {
    docs.value.push({
      key: nextKey(),
      name: '',
      description: '',
      mandatory: true,
      mimeTypeId: '',
      type: 'UPLOAD',
    });
  }
}
function remove(d: DocDraft): void {
  if (d.id && props.referenced.has(d.id)) {
    blocked.value = {
      ...blocked.value,
      [d.key]: 'This document cannot be deleted because it is linked to one or more validation rules.',
    };
    return;
  }
  docs.value = docs.value.filter((x) => x.key !== d.key);
}

const hasEidasDraft = computed(() => docs.value.some((d) => d.type === 'EIDAS'));
const eidasDisabled = computed(() => props.savedHasEidas || hasEidasDraft.value);
</script>

<template>
  <div class="space-y-3" data-testid="document-editor">
    <div
      v-for="d in docs"
      :key="d.key"
      class="rounded border border-slate-300 p-3 space-y-2"
      data-testid="document-template-form"
      :data-document-type="d.type"
    >
      <div class="flex items-center gap-2">
        <span class="text-xs rounded bg-slate-200 px-2 py-0.5">{{ DOCUMENT_TYPE_LABELS[d.type] }}</span>
        <button
          type="button"
          class="ml-auto text-red-700"
          :aria-label="'Delete document ' + (d.name || 'New document')"
          title="Delete"
          data-testid="document-template-delete"
          @click="remove(d)"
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
      </div>
      <p v-if="blocked[d.key]" class="field-error" role="alert" data-testid="document-linked">
        {{ blocked[d.key] }}
      </p>
      <div class="grid grid-cols-1 md:grid-cols-2 gap-3">
        <div>
          <label :for="'doc-' + d.key + '-name'" class="label">Document Name *</label>
          <input
            :id="'doc-' + d.key + '-name'"
            v-model="d.name"
            :class="['input', docErrors(d).name ? 'border-red-600' : '']"
            type="text"
            maxlength="60"
            data-testid="document-template-name"
          />
          <p v-if="docErrors(d).name" class="field-error">{{ docErrors(d).name }}</p>
        </div>
        <div>
          <label :for="'doc-' + d.key + '-description'" class="label">Document Description *</label>
          <input
            :id="'doc-' + d.key + '-description'"
            v-model="d.description"
            :class="['input', docErrors(d).description ? 'border-red-600' : '']"
            type="text"
            maxlength="300"
            data-testid="document-template-description"
          />
          <p v-if="docErrors(d).description" class="field-error">{{ docErrors(d).description }}</p>
        </div>
        <div>
          <label :for="'doc-' + d.key + '-mime'" class="label">MIME type *</label>
          <select
            :id="'doc-' + d.key + '-mime'"
            v-model="d.mimeTypeId"
            :class="['input', docErrors(d).mimeTypeId ? 'border-red-600' : '']"
            data-testid="document-template-mime-type"
          >
            <option value="" disabled>Select a MIME type</option>
            <option v-for="m in mimeTypes" :key="m.id" :value="m.id">{{ m.value }}</option>
          </select>
          <p v-if="docErrors(d).mimeTypeId" class="field-error">{{ docErrors(d).mimeTypeId }}</p>
        </div>
        <div>
          <label :for="'doc-' + d.key + '-type'" class="label">Document Type</label>
          <input
            :id="'doc-' + d.key + '-type'"
            class="input"
            type="text"
            readonly
            :value="d.type === 'EIDAS' ? 'eIDAS' : 'User Upload'"
            data-testid="document-template-type"
          />
        </div>
      </div>
      <label class="flex items-center gap-2">
        <input
          v-model="d.mandatory"
          type="checkbox"
          role="switch"
          :aria-checked="d.mandatory"
          data-testid="document-template-mandatory"
        />
        Mandatory
      </label>
    </div>
    <div class="relative">
      <button
        type="button"
        class="btn-secondary"
        aria-haspopup="menu"
        :aria-expanded="showMenu"
        data-testid="add-documents"
        @click="showMenu = !showMenu"
      >
        Add Documents
      </button>
      <ul
        v-if="showMenu"
        role="menu"
        class="absolute z-10 mt-1 w-80 rounded border border-slate-300 bg-white shadow"
      >
        <li role="none">
          <button
            type="button"
            role="menuitem"
            class="block w-full text-left px-3 py-1.5 hover:bg-slate-100"
            data-testid="add-document-upload"
            @click="add('UPLOAD')"
          >
            User Upload
          </button>
        </li>
        <li v-if="config.eidasEnabled" role="none">
          <button
            type="button"
            role="menuitem"
            class="block w-full text-left px-3 py-1.5 hover:bg-slate-100 disabled:text-slate-400 disabled:cursor-not-allowed"
            :disabled="eidasDisabled"
            :aria-disabled="eidasDisabled"
            data-testid="add-document-eidas"
            @click="add('EIDAS')"
          >
            eIDAS document
          </button>
          <p v-if="eidasDisabled" class="px-3 pb-2 text-xs text-slate-600" data-testid="eidas-document-limit">
            Only one eIDAS document is allowed for each onboarding procedure template
          </p>
        </li>
      </ul>
    </div>
  </div>
</template>
