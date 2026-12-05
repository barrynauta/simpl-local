<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { api, errorText } from '../lib/api';
import { config } from '../lib/config';
import { DOCUMENT_TYPE_LABELS, participantTypeLabel, UNIT_LABELS } from '../lib/labels';
import { docsValid, fromDocDraft, toDocDraft, type DocDraft } from '../lib/documents';
import { newDraft, referencedDocuments, toDraft, toRule, treeValid, type RuleDraft } from '../lib/rules';
import { notify } from '../lib/ui';
import DocumentListEditor from './DocumentListEditor.vue';
import RuleEditor from './RuleEditor.vue';
import RuleSummary from './RuleSummary.vue';
import TabBar from './TabBar.vue';
import ConfirmDialog from './ConfirmDialog.vue';
import AttributePicker from './AttributePicker.vue';
import type {
  EidasAttribute,
  IdentityAttribute,
  MimeType,
  Ref,
  Rule,
  RuleType,
  Template,
} from '../lib/types';

const props = defineProps<{
  participantType: Ref;
  template?: Template;
  mimeTypes: MimeType[];
  eidasAttributes: EidasAttribute[];
  catalogue: string[] | null;
}>();
const emit = defineEmits<{ saved: [] }>();

const WARNING =
  'Make sure the application instructions info accurately explains the required documents and rules defined in this section.';

const mode = ref<'view' | 'create' | 'general'>('view');
const sub = ref('documents');
const busy = ref(false);
const timeframe = ref<number | null>(null);
const unit = ref('');
const instructions = ref('');
const createDocs = ref<DocDraft[]>([]);
const docEdit = ref(false);
const docDrafts = ref<DocDraft[]>([]);
const rules = ref<Rule[]>([]);
const rulesEdit = ref(false);
const ruleDrafts = ref<RuleDraft[]>([]);
const showRuleMenu = ref(false);
const pendingRuleDelete = ref<RuleDraft | null>(null);
const attrs = ref<string[]>([]);
const attrEdit = ref(false);
const attrDraft = ref<string[]>([]);
const showPicker = ref(false);

const subTabs = [
  { key: 'documents', label: 'Documents' },
  { key: 'rules', label: 'Rules' },
  { key: 'attributes', label: 'Identity Attributes' },
];
const typeLabel = computed(() => participantTypeLabel(props.participantType.value));
const savedDocs = computed(() => props.template?.documentTemplates ?? []);
const savedHasEidas = computed(() => savedDocs.value.some((d) => d.type === 'EIDAS'));
const referenced = computed(() => referencedDocuments(rules.value));
const showRuleDelete = computed({
  get: () => pendingRuleDelete.value !== null,
  set: (v: boolean) => {
    if (!v) pendingRuleDelete.value = null;
  },
});

const generalErrors = computed(() => {
  const e: Record<string, string> = {};
  const t = timeframe.value;
  if (t === null || !Number.isInteger(t) || t < 1 || t > 1000)
    e.timeframe = 'Enter a whole number from 1 to 1000.';
  if (!unit.value) e.unit = 'Time unit is required.';
  if (instructions.value.length > 2000)
    e.instructions = 'Application instructions must be at most 2000 characters.';
  return e;
});
const generalValid = computed(() => Object.keys(generalErrors.value).length === 0);
const createValid = computed(
  () => generalValid.value && createDocs.value.length > 0 && docsValid(createDocs.value),
);
const rulesValid = computed(() => ruleDrafts.value.every(treeValid));

function body(documentTemplates = savedDocs.value.map(toDocDraft).map(fromDocDraft)) {
  const t = props.template;
  const out: Record<string, unknown> = {
    participantType: { id: props.participantType.id },
    documentTemplates,
    identityAttributes: (t?.identityAttributes ?? []).map((a) => ({ code: a.code })),
    expirationTimeframe: mode.value === 'view' ? t?.expirationTimeframe : timeframe.value,
    expirationTimeframeTimeUnit: mode.value === 'view' ? t?.expirationTimeframeTimeUnit : unit.value,
  };
  if (t?.description) out.description = t.description;
  const instr = mode.value === 'view' ? (t?.applicationInstructions ?? '') : instructions.value;
  if (instr.trim()) out.applicationInstructions = instr;
  return out;
}

function startCreate(): void {
  mode.value = 'create';
  timeframe.value = 30;
  unit.value = 'DAY';
  instructions.value = '';
  createDocs.value = [];
}
function startGeneral(): void {
  mode.value = 'general';
  timeframe.value = props.template?.expirationTimeframe ?? 30;
  unit.value = props.template?.expirationTimeframeTimeUnit ?? 'DAY';
  instructions.value = props.template?.applicationInstructions ?? '';
}

async function create(): Promise<void> {
  busy.value = true;
  try {
    await api('POST', '/v1/onboardingProcedureTemplates', body(createDocs.value.map(fromDocDraft)));
    notify('The onboarding procedure template has been saved.');
    mode.value = 'view';
    emit('saved');
  } catch (e) {
    notify(errorText(e), 'error');
  } finally {
    busy.value = false;
  }
}
async function saveGeneral(): Promise<void> {
  busy.value = true;
  try {
    await api('PUT', `/v1/onboardingProcedureTemplates/${props.template!.id}`, body());
    notify('The onboarding procedure template has been saved.');
    mode.value = 'view';
    emit('saved');
  } catch (e) {
    notify(errorText(e), 'error');
  } finally {
    busy.value = false;
  }
}

function startDocEdit(): void {
  docDrafts.value = savedDocs.value.map(toDocDraft);
  docEdit.value = true;
}
async function saveDocs(): Promise<void> {
  busy.value = true;
  try {
    await api(
      'PUT',
      `/v1/onboardingProcedureTemplates/${props.template!.id}`,
      body(docDrafts.value.map(fromDocDraft)),
    );
    notify('The documents have been saved.');
    docEdit.value = false;
    emit('saved');
  } catch (e) {
    notify(errorText(e), 'error');
  } finally {
    busy.value = false;
  }
}

async function loadRules(): Promise<void> {
  if (!props.template) return;
  try {
    const res = await api<{ content: Rule[] }>(
      'GET',
      `/v1/onboardingProcedureTemplates/${props.template.id}/validationRules`,
    );
    rules.value = res.content ?? [];
  } catch (e) {
    notify(errorText(e), 'error');
  }
}
function startRulesEdit(): void {
  ruleDrafts.value = rules.value.map(toDraft);
  rulesEdit.value = true;
}
function addRule(t: RuleType): void {
  showRuleMenu.value = false;
  ruleDrafts.value.push(newDraft(t, savedDocs.value));
}
async function confirmRuleDelete(): Promise<void> {
  const d = pendingRuleDelete.value;
  if (!d) return;
  if (d.id) {
    try {
      await api('DELETE', `/v1/onboardingProcedureTemplates/${props.template!.id}/validationRules/${d.id}`);
      rules.value = rules.value.filter((r) => r.id !== d.id);
      notify('The rule has been deleted.');
    } catch (e) {
      notify(errorText(e), 'error');
      pendingRuleDelete.value = null;
      return;
    }
  }
  ruleDrafts.value = ruleDrafts.value.filter((x) => x.key !== d.key);
  pendingRuleDelete.value = null;
}
async function saveRules(): Promise<void> {
  busy.value = true;
  try {
    const res = await api<{ content: Rule[] }>(
      'PUT',
      `/v1/onboardingProcedureTemplates/${props.template!.id}/validationRules`,
      {
        content: ruleDrafts.value.map(toRule),
      },
    );
    rules.value = res.content ?? [];
    rulesEdit.value = false;
    notify('The rules have been saved.');
  } catch (e) {
    notify(errorText(e), 'error');
  } finally {
    busy.value = false;
  }
}

async function loadAttrs(): Promise<void> {
  if (!props.template) return;
  try {
    const list = await api<IdentityAttribute[]>(
      'GET',
      `/v1/onboardingProcedureTemplates/${props.template.id}/identityAttributes`,
    );
    attrs.value = list.map((a) => a.code);
  } catch {
    attrs.value = (props.template.identityAttributes ?? []).map((a) => a.code);
  }
}
function startAttrEdit(): void {
  attrDraft.value = [...attrs.value];
  attrEdit.value = true;
}
async function saveAttrs(): Promise<void> {
  busy.value = true;
  try {
    const list = await api<IdentityAttribute[]>(
      'PUT',
      `/v1/onboardingProcedureTemplates/${props.template!.id}/identityAttributes`,
      attrDraft.value.map((code) => ({ code })),
    );
    attrs.value = (list ?? []).map((a) => a.code);
    attrEdit.value = false;
    notify('The identity attributes have been saved.');
  } catch (e) {
    notify(errorText(e), 'error');
  } finally {
    busy.value = false;
  }
}

const ruleMenu = computed(() => {
  const items: { type: RuleType; label: string; disabled?: boolean }[] = [
    { type: 'DOCUMENT_PRESENCE_CHECK', label: 'Presence check rule' },
    { type: 'DOCUMENT_CONTENT_CHECK', label: 'Content check rule' },
    { type: 'COMPOSITE', label: 'Composite rule' },
  ];
  if (config.eidasEnabled) items.push({ type: 'EIDAS', label: 'eIDAS rule', disabled: !savedHasEidas.value });
  return items;
});

onMounted(async () => {
  await Promise.all([loadRules(), loadAttrs()]);
});
</script>

<template>
  <section class="space-y-4" data-testid="template-panel" :data-participant-type="participantType.value">
    <template v-if="!template && mode !== 'create'">
      <div class="card" data-testid="no-template">
        <p class="mb-3">
          No onboarding procedure template is defined for the participant type {{ typeLabel }} yet.
        </p>
        <button type="button" class="btn-primary" data-testid="define-procedure" @click="startCreate">
          Define Onboarding Procedure
        </button>
      </div>
    </template>

    <form
      v-if="mode === 'create' || mode === 'general'"
      class="card space-y-3"
      novalidate
      data-testid="template-form"
      @submit.prevent="mode === 'create' ? create() : saveGeneral()"
    >
      <h2 class="text-lg font-semibold">{{ typeLabel }}</h2>
      <div class="grid grid-cols-1 md:grid-cols-2 gap-3">
        <div>
          <label for="tpl-timeframe" class="label">Expiration timeframe *</label>
          <input
            id="tpl-timeframe"
            v-model.number="timeframe"
            class="input"
            type="number"
            min="1"
            max="1000"
            step="1"
            required
            data-testid="template-timeframe"
          />
          <p v-if="generalErrors.timeframe" class="field-error">{{ generalErrors.timeframe }}</p>
        </div>
        <div>
          <label for="tpl-unit" class="label">Time unit *</label>
          <select id="tpl-unit" v-model="unit" class="input" required data-testid="template-unit">
            <option value="" disabled>Select a time unit</option>
            <option v-for="(label, v) in UNIT_LABELS" :key="v" :value="v">{{ label }}</option>
          </select>
          <p v-if="generalErrors.unit" class="field-error">{{ generalErrors.unit }}</p>
        </div>
      </div>
      <div>
        <label for="tpl-instructions" class="label">Application instructions</label>
        <textarea
          id="tpl-instructions"
          v-model="instructions"
          class="input"
          rows="4"
          maxlength="2100"
          data-testid="template-instructions"
        ></textarea>
        <p v-if="generalErrors.instructions" class="field-error">{{ generalErrors.instructions }}</p>
      </div>
      <template v-if="mode === 'create'">
        <h3 class="font-semibold">Documents</h3>
        <p v-if="createDocs.length === 0" class="text-sm text-slate-600">Add at least one document.</p>
        <DocumentListEditor
          v-model="createDocs"
          :mime-types="mimeTypes"
          :referenced="new Set()"
          :saved-has-eidas="false"
        />
      </template>
      <div class="flex gap-2">
        <button
          type="submit"
          class="btn-primary"
          :disabled="busy || (mode === 'create' ? !createValid : !generalValid)"
          data-testid="save-changes"
        >
          Save Changes
        </button>
        <button type="button" class="btn-secondary" data-testid="cancel-edit" @click="mode = 'view'">
          Cancel
        </button>
      </div>
    </form>

    <template v-if="template && mode === 'view'">
      <div class="card space-y-2" data-testid="template-details">
        <div class="flex items-center gap-2">
          <h2 class="text-lg font-semibold" data-testid="template-participant-type">{{ typeLabel }}</h2>
          <button
            type="button"
            class="btn-secondary ml-auto"
            data-testid="edit-template"
            @click="startGeneral"
          >
            Edit
          </button>
        </div>
        <dl class="grid grid-cols-1 sm:grid-cols-2 gap-2">
          <div>
            <dt class="label">Expiration timeframe</dt>
            <dd data-testid="template-expiration">
              {{ template.expirationTimeframe }} {{ UNIT_LABELS[template.expirationTimeframeTimeUnit] }}
            </dd>
          </div>
          <div v-if="template.applicationInstructions">
            <dt class="label">Application instructions</dt>
            <dd class="plain-text" data-testid="template-instructions-view">
              {{ template.applicationInstructions }}
            </dd>
          </div>
        </dl>
      </div>

      <TabBar
        v-model="sub"
        :tabs="subTabs"
        :id-prefix="'tpl-' + participantType.value"
        label="Onboarding procedure template"
      />

      <div
        v-show="sub === 'documents'"
        role="tabpanel"
        :aria-labelledby="'tpl-' + participantType.value + '-tab-documents'"
        class="card space-y-3"
        data-testid="documents-panel"
      >
        <template v-if="!docEdit">
          <button type="button" class="btn-secondary" data-testid="edit-documents" @click="startDocEdit">
            Edit Documents
          </button>
          <table class="table" data-testid="document-templates">
            <thead>
              <tr>
                <th scope="col">Document Name</th>
                <th scope="col">Document Description</th>
                <th scope="col">Mandatory</th>
                <th scope="col">Document Type</th>
                <th scope="col">MIME type</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="d in savedDocs" :key="d.id" data-testid="document-template">
                <td>{{ d.name }}</td>
                <td class="plain-text">{{ d.description }}</td>
                <td>{{ d.mandatory ? 'Yes' : 'No' }}</td>
                <td>{{ DOCUMENT_TYPE_LABELS[d.type ?? 'UPLOAD'] }}</td>
                <td>{{ d.mimeType?.value }}</td>
              </tr>
            </tbody>
          </table>
        </template>
        <template v-else>
          <p
            class="rounded bg-amber-50 border border-amber-300 p-2 text-sm"
            data-testid="instructions-warning"
          >
            {{ WARNING }}
          </p>
          <DocumentListEditor
            v-model="docDrafts"
            :mime-types="mimeTypes"
            :referenced="referenced"
            :saved-has-eidas="savedHasEidas"
          />
          <div class="flex gap-2">
            <button
              type="button"
              class="btn-primary"
              :disabled="busy || docDrafts.length === 0 || !docsValid(docDrafts)"
              data-testid="save-changes"
              @click="saveDocs"
            >
              Save Changes
            </button>
            <button type="button" class="btn-secondary" data-testid="cancel-edit" @click="docEdit = false">
              Cancel
            </button>
          </div>
        </template>
      </div>

      <div
        v-show="sub === 'rules'"
        role="tabpanel"
        :aria-labelledby="'tpl-' + participantType.value + '-tab-rules'"
        class="card space-y-3"
        data-testid="rules-panel"
      >
        <p v-if="savedDocs.length === 0" data-testid="no-documents-for-rules">
          No rules can be created if there are no documents
        </p>
        <template v-else-if="!rulesEdit">
          <button type="button" class="btn-secondary" data-testid="edit-rules" @click="startRulesEdit">
            Edit Rules
          </button>
          <p v-if="rules.length === 0" data-testid="no-rules">No rules have been created</p>
          <ul v-else class="divide-y divide-slate-200" data-testid="rules">
            <RuleSummary v-for="r in rules" :key="r.id" :rule="r" :documents="savedDocs" :depth="1" />
          </ul>
        </template>
        <template v-else>
          <p
            class="rounded bg-amber-50 border border-amber-300 p-2 text-sm"
            data-testid="instructions-warning"
          >
            {{ WARNING }}
          </p>
          <p v-if="ruleDrafts.length === 0" data-testid="no-rules">No rules have been created</p>
          <RuleEditor
            v-for="d in ruleDrafts"
            :key="d.key"
            :draft="d"
            :depth="1"
            :documents="savedDocs"
            :eidas-attributes="eidasAttributes"
            @remove="pendingRuleDelete = d"
          />
          <div class="relative">
            <button
              type="button"
              class="btn-secondary"
              aria-haspopup="menu"
              :aria-expanded="showRuleMenu"
              data-testid="add-rules"
              @click="showRuleMenu = !showRuleMenu"
            >
              Add Rules
            </button>
            <ul
              v-if="showRuleMenu"
              role="menu"
              class="absolute z-10 mt-1 w-80 rounded border border-slate-300 bg-white shadow"
            >
              <li v-for="m in ruleMenu" :key="m.type" role="none">
                <button
                  type="button"
                  role="menuitem"
                  class="block w-full text-left px-3 py-1.5 hover:bg-slate-100 disabled:text-slate-400 disabled:cursor-not-allowed"
                  :disabled="m.disabled"
                  :aria-disabled="m.disabled"
                  :data-testid="'add-rule-' + m.type"
                  @click="addRule(m.type)"
                >
                  {{ m.label }}
                </button>
                <p
                  v-if="m.type === 'EIDAS' && m.disabled"
                  class="px-3 pb-2 text-xs text-slate-600"
                  data-testid="eidas-rule-hint"
                >
                  Please create an eIDAS document template to enable eIDAS rules
                </p>
              </li>
            </ul>
          </div>
          <div class="flex gap-2">
            <button
              type="button"
              class="btn-primary"
              :disabled="busy || !rulesValid"
              data-testid="save-changes"
              @click="saveRules"
            >
              Save Changes
            </button>
            <button type="button" class="btn-secondary" data-testid="cancel-edit" @click="rulesEdit = false">
              Cancel
            </button>
          </div>
        </template>
      </div>

      <div
        v-show="sub === 'attributes'"
        role="tabpanel"
        :aria-labelledby="'tpl-' + participantType.value + '-tab-attributes'"
        class="card space-y-3"
        data-testid="attributes-panel"
      >
        <template v-if="!attrEdit">
          <button type="button" class="btn-secondary" data-testid="edit-attributes" @click="startAttrEdit">
            Edit Attributes
          </button>
          <p v-if="attrs.length === 0" class="text-sm text-slate-600" data-testid="no-attributes">
            No identity attributes are linked to this template.
          </p>
          <ul data-testid="identity-attributes">
            <li v-for="c in attrs" :key="c" data-testid="identity-attribute">{{ c }}</li>
          </ul>
        </template>
        <template v-else>
          <div class="flex gap-2">
            <button
              type="button"
              class="btn-secondary"
              data-testid="add-attribute"
              @click="showPicker = true"
            >
              Add Attribute
            </button>
            <button
              type="button"
              class="btn-primary"
              :disabled="busy"
              data-testid="save-attributes"
              @click="saveAttrs"
            >
              Save
            </button>
            <button type="button" class="btn-secondary" data-testid="cancel-edit" @click="attrEdit = false">
              Cancel
            </button>
          </div>
          <ul data-testid="identity-attributes">
            <li
              v-for="c in attrDraft"
              :key="c"
              class="flex items-center gap-2 py-1"
              data-testid="identity-attribute"
            >
              <span>{{ c }}</span>
              <button
                type="button"
                class="text-red-700"
                :aria-label="'Remove ' + c"
                title="Remove"
                data-testid="remove-attribute"
                @click="attrDraft = attrDraft.filter((x) => x !== c)"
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
          <AttributePicker
            v-model:visible="showPicker"
            :catalogue="catalogue"
            :present="attrDraft"
            @add="(codes) => (attrDraft = [...attrDraft, ...codes])"
          />
        </template>
      </div>
    </template>
    <ConfirmDialog
      v-model:visible="showRuleDelete"
      header="Delete rule"
      text="Do you want to delete this rule?"
      confirm-label="Delete"
      danger
      testid="delete-rule-dialog"
      @confirm="confirmRuleDelete"
    />
  </section>
</template>
