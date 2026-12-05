<script setup lang="ts">
import { computed, ref } from 'vue';
import { CONDITION_LABELS, PERSON_TYPE_LABELS, RULE_TYPE_LABELS, STRATEGY_LABELS } from '../lib/labels';
import { MAX_DEPTH, newDraft, ruleErrors, type RuleDraft } from '../lib/rules';
import type { DocumentTemplate, EidasAttribute, RuleType } from '../lib/types';
import ConfirmDialog from './ConfirmDialog.vue';

defineOptions({ name: 'RuleEditor' });

const props = defineProps<{
  draft: RuleDraft;
  depth: number;
  documents: DocumentTemplate[];
  eidasAttributes: EidasAttribute[];
}>();
const emit = defineEmits<{ remove: [] }>();

const d = props.draft;
const errors = computed(() => ruleErrors(props.draft));
const expanded = ref<Record<number, boolean>>({});
const showChildMenu = ref(false);
const pendingRemoval = ref<number | null>(null);
const showRemoveChild = computed({
  get: () => pendingRemoval.value !== null,
  set: (v: boolean) => {
    if (!v) pendingRemoval.value = null;
  },
});

const id = (f: string) => `rule-${d.key}-${f}`;
const uploadDocuments = computed(() => props.documents.filter((x) => x.type !== 'EIDAS' && x.id));
const eidasDocuments = computed(() => props.documents.filter((x) => x.type === 'EIDAS' && x.id));
const attributeOptions = computed(() =>
  props.eidasAttributes.filter((a) => !d.eidasPersonType || a.personType === d.eidasPersonType),
);
const childTypes = computed<RuleType[]>(() => {
  const types: RuleType[] = ['DOCUMENT_PRESENCE_CHECK', 'DOCUMENT_CONTENT_CHECK'];
  if (props.depth + 1 < MAX_DEPTH) types.push('COMPOSITE');
  return types;
});
const canAddChild = computed(() => props.depth < MAX_DEPTH && d.rules.length < 10);

function addChild(t: RuleType): void {
  const c = newDraft(t, props.documents);
  d.rules.push(c);
  expanded.value[c.key] = true;
  showChildMenu.value = false;
}
function confirmRemoveChild(): void {
  if (pendingRemoval.value === null) return;
  const i = d.rules.findIndex((c) => c.key === pendingRemoval.value);
  if (i >= 0) d.rules.splice(i, 1);
  pendingRemoval.value = null;
}
function personChanged(): void {
  const a = props.eidasAttributes.find((x) => x.id === d.eidasAttributeId);
  if (a && a.personType !== d.eidasPersonType) d.eidasAttributeId = '';
}
const invalid = (f: keyof RuleDraft) => (errors.value[f] ? 'border-red-600 ring-1 ring-red-600' : '');
</script>

<template>
  <div
    :class="[
      'rounded border p-3 space-y-3',
      depth > 1 ? 'border-slate-200 bg-slate-50' : 'border-slate-300 bg-white',
    ]"
    data-testid="rule-editor"
    :data-rule-type="d.ruleType"
  >
    <div class="flex items-center gap-2">
      <span class="text-xs rounded bg-slate-200 px-2 py-0.5" data-testid="rule-type">{{
        RULE_TYPE_LABELS[d.ruleType]
      }}</span>
      <span class="font-medium">{{ d.name || 'New rule' }}</span>
      <button
        type="button"
        class="ml-auto text-red-700"
        :aria-label="'Delete rule ' + (d.name || 'New rule')"
        title="Delete"
        data-testid="rule-delete"
        @click="emit('remove')"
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
    <div class="grid grid-cols-1 md:grid-cols-2 gap-3">
      <div>
        <label :for="id('name')" class="label">Rule Name *</label>
        <input
          :id="id('name')"
          v-model="d.name"
          :class="['input', invalid('name')]"
          type="text"
          maxlength="300"
          :aria-invalid="!!errors.name"
          data-testid="rule-name"
        />
        <p v-if="errors.name" class="field-error">{{ errors.name }}</p>
      </div>
      <div>
        <label :for="id('description')" class="label">Rule Description *</label>
        <input
          :id="id('description')"
          v-model="d.description"
          :class="['input', invalid('description')]"
          type="text"
          maxlength="600"
          :aria-invalid="!!errors.description"
          data-testid="rule-description"
        />
        <p v-if="errors.description" class="field-error">{{ errors.description }}</p>
      </div>
      <div v-if="d.ruleType !== 'COMPOSITE'">
        <label :for="id('document')" class="label">Document *</label>
        <select
          :id="id('document')"
          v-model="d.documentTemplateId"
          :class="['input', invalid('documentTemplateId')]"
          :disabled="d.ruleType === 'EIDAS'"
          :aria-invalid="!!errors.documentTemplateId"
          data-testid="rule-document"
        >
          <option value="" disabled>Select a document</option>
          <option
            v-for="x in d.ruleType === 'EIDAS' ? eidasDocuments : uploadDocuments"
            :key="x.id"
            :value="x.id"
          >
            {{ x.name }}
          </option>
        </select>
        <p v-if="errors.documentTemplateId" class="field-error">{{ errors.documentTemplateId }}</p>
      </div>
      <div v-if="d.ruleType === 'COMPOSITE'">
        <label :for="id('strategy')" class="label">Strategy *</label>
        <select :id="id('strategy')" v-model="d.strategy" class="input" data-testid="rule-strategy">
          <option v-for="(label, v) in STRATEGY_LABELS" :key="v" :value="v">{{ label }}</option>
        </select>
      </div>
      <div v-if="d.ruleType === 'DOCUMENT_CONTENT_CHECK'">
        <label :for="id('uri')" class="label">Validation service URL *</label>
        <input
          :id="id('uri')"
          v-model="d.validationUri"
          :class="['input', invalid('validationUri')]"
          type="url"
          placeholder="https://"
          :aria-invalid="!!errors.validationUri"
          data-testid="rule-validation-uri"
        />
        <p v-if="errors.validationUri" class="field-error">{{ errors.validationUri }}</p>
      </div>
      <div>
        <label :for="id('since')" class="label">Valid since *</label>
        <input
          :id="id('since')"
          v-model="d.validSince"
          :class="['input', invalid('validSince')]"
          type="date"
          :aria-invalid="!!errors.validSince"
          data-testid="rule-valid-since"
        />
        <p v-if="errors.validSince" class="field-error">{{ errors.validSince }}</p>
      </div>
      <div>
        <label :for="id('to')" class="label">Valid to</label>
        <input
          :id="id('to')"
          v-model="d.validTo"
          :class="['input', invalid('validTo')]"
          type="date"
          :aria-invalid="!!errors.validTo"
          data-testid="rule-valid-to"
        />
        <p v-if="errors.validTo" class="field-error">{{ errors.validTo }}</p>
      </div>
    </div>
    <div class="flex flex-wrap gap-4">
      <label class="flex items-center gap-1"
        ><input v-model="d.active" type="checkbox" data-testid="rule-enabled" /> Enabled</label
      >
      <label class="flex items-center gap-1"
        ><input v-model="d.required" type="checkbox" data-testid="rule-required" /> Required</label
      >
      <label class="flex items-center gap-1"
        ><input v-model="d.forApproval" type="checkbox" data-testid="rule-auto-approval" /> Auto
        approval</label
      >
    </div>

    <div v-if="d.ruleType === 'EIDAS'" class="grid grid-cols-1 md:grid-cols-2 gap-3">
      <fieldset>
        <legend class="label">eIDAS person type *</legend>
        <label v-for="(label, v) in PERSON_TYPE_LABELS" :key="v" class="mr-4 inline-flex items-center gap-1">
          <input
            v-model="d.eidasPersonType"
            type="radio"
            :name="id('person')"
            :value="v"
            :data-testid="'rule-person-type-' + v"
            @change="personChanged"
          />
          {{ label }}
        </label>
        <p v-if="errors.eidasPersonType" class="field-error">{{ errors.eidasPersonType }}</p>
      </fieldset>
      <div>
        <label :for="id('attr')" class="label">eIDAS Attribute *</label>
        <select
          :id="id('attr')"
          v-model="d.eidasAttributeId"
          :class="['input', invalid('eidasAttributeId')]"
          :aria-invalid="!!errors.eidasAttributeId"
          data-testid="rule-eidas-attribute"
        >
          <option value="" disabled>Select an eIDAS attribute</option>
          <option v-for="a in attributeOptions" :key="a.id" :value="a.id">
            {{ a.humanReadableName || a.friendlyName }}
          </option>
        </select>
        <p v-if="errors.eidasAttributeId" class="field-error">{{ errors.eidasAttributeId }}</p>
      </div>
      <div>
        <label :for="id('cond')" class="label">Condition *</label>
        <select
          :id="id('cond')"
          v-model="d.eidasAttributeCondition"
          :class="['input', invalid('eidasAttributeCondition')]"
          :aria-invalid="!!errors.eidasAttributeCondition"
          data-testid="rule-condition"
        >
          <option value="" disabled>Select a condition</option>
          <option v-for="(label, v) in CONDITION_LABELS" :key="v" :value="v">{{ label }}</option>
        </select>
        <p v-if="errors.eidasAttributeCondition" class="field-error">{{ errors.eidasAttributeCondition }}</p>
      </div>
      <div>
        <label :for="id('value')" class="label"
          >Value<span v-if="d.eidasAttributeCondition === 'CONTAINS'"> *</span></label
        >
        <input
          :id="id('value')"
          v-model="d.eidasAttributeValue"
          :class="['input', invalid('eidasAttributeValue')]"
          type="text"
          :disabled="d.eidasAttributeCondition !== 'CONTAINS'"
          :aria-invalid="!!errors.eidasAttributeValue"
          data-testid="rule-value"
        />
        <p v-if="errors.eidasAttributeValue" class="field-error">{{ errors.eidasAttributeValue }}</p>
      </div>
    </div>

    <div v-if="d.ruleType === 'COMPOSITE'" class="space-y-2" data-testid="rule-children">
      <p class="label">Child rules</p>
      <p v-if="errors.rules" class="field-error" data-testid="rule-children-error">{{ errors.rules }}</p>
      <div
        v-for="c in d.rules"
        :key="c.key"
        :class="['rounded border', expanded[c.key] ? 'border-blue-500' : 'border-slate-200']"
        data-testid="rule-child"
      >
        <div class="flex items-center gap-2 px-2 py-1">
          <span class="text-xs rounded bg-slate-200 px-2 py-0.5">{{ RULE_TYPE_LABELS[c.ruleType] }}</span>
          <span class="flex-1">{{ c.name || 'New rule' }}</span>
          <button
            type="button"
            class="btn-secondary"
            :aria-label="'Edit child rule ' + (c.name || 'New rule')"
            :aria-expanded="!!expanded[c.key]"
            data-testid="rule-child-edit"
            @click="expanded[c.key] = !expanded[c.key]"
          >
            Edit
          </button>
          <button
            type="button"
            class="text-red-700"
            :aria-label="'Remove child rule ' + (c.name || 'New rule')"
            title="Remove"
            data-testid="rule-child-remove"
            @click="pendingRemoval = c.key"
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
        <div v-if="expanded[c.key]" class="p-2">
          <RuleEditor
            :draft="c"
            :depth="depth + 1"
            :documents="documents"
            :eidas-attributes="eidasAttributes"
            @remove="pendingRemoval = c.key"
          />
        </div>
      </div>
      <div class="relative">
        <button
          type="button"
          class="btn-secondary"
          :disabled="!canAddChild"
          aria-haspopup="menu"
          :aria-expanded="showChildMenu"
          data-testid="rule-add-child"
          @click="showChildMenu = !showChildMenu"
        >
          Add child rule
        </button>
        <ul
          v-if="showChildMenu"
          role="menu"
          class="absolute z-10 mt-1 w-56 rounded border border-slate-300 bg-white shadow"
        >
          <li v-for="t in childTypes" :key="t" role="none">
            <button
              type="button"
              role="menuitem"
              class="block w-full text-left px-3 py-1.5 hover:bg-slate-100"
              :data-testid="'rule-add-child-' + t"
              @click="addChild(t)"
            >
              {{ RULE_TYPE_LABELS[t] }}
            </button>
          </li>
        </ul>
      </div>
    </div>
    <ConfirmDialog
      v-model:visible="showRemoveChild"
      header="Remove child rule"
      text="Do you want to remove this child rule?"
      confirm-label="Remove"
      danger
      testid="remove-child-dialog"
      @confirm="confirmRemoveChild"
    />
  </div>
</template>
