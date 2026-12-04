<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import Dialog from 'primevue/dialog'
import { api, errorText, type DocumentTemplate, type EidasAttribute, type MimeType, type Page, type Rule, type Template } from '../api'
import { PARTICIPANT, PARTICIPANT_IDS, UNIT, DOC_TYPE } from '../labels'
import { config } from '../config'
import { newRule, ruleBody, ruleErrors } from '../rules'
import RuleEditor from '../components/RuleEditor.vue'
import RuleView from '../components/RuleView.vue'
import ConfirmDialog from '../components/ConfirmDialog.vue'

// SIMPL-4746, 4747, 9746, 18234, 8887, 20516, 20517, 7923, 10511, 8500, 20250, 24262, 8227 (T2IAA_M, D27).
const INSTRUCTIONS_WARNING = 'Make sure the application instructions info accurately explains the required documents and rules defined in this section.'
const EIDAS_DOC = { name: 'eIDAS Document', description: 'eIDAS Document. Upload your eID identity' }
const eidasEnabled = config.eidasEnabled

const templates = ref<Template[]>([])
const mimeTypes = ref<MimeType[]>([])
const eidasAttrs = ref<EidasAttribute[]>([])
const type = ref('CONSUMER')
const section = ref<'documents' | 'rules' | 'attributes'>('documents')
const error = ref('')
const feedback = ref('')
const loaded = ref(false)

const current = computed(() => templates.value.find((t) => t.participantType.value === type.value))

// General form, used for create (Define Onboarding Procedure) and edit.
const form = ref<{ description: string; expirationTimeframe: number; unit: string; instructions: string } | null>(null)
const creating = ref(false)
// Edit buffers
const docsEdit = ref<DocumentTemplate[] | null>(null)
const rulesEdit = ref<Rule[] | null>(null)
const rules = ref<Rule[]>([])
const attrsEdit = ref<string[] | null>(null)
const newAttr = ref('')
const addAttrOpen = ref(false)
const addDocMenu = ref(false)
const addRuleMenu = ref(false)
const ruleToRemove = ref<number | null>(null)
const confirmDeleteTemplate = ref(false)

const docsForRules = computed(() => current.value?.documentTemplates ?? [])
const hasEidasDoc = (list: DocumentTemplate[]) => list.some((d) => d.type === 'EIDAS')
const ruleErrorCount = computed(() => (rulesEdit.value ?? []).reduce((n, r) => n + ruleErrors(r, 1, eidasAttrs.value).length, 0))
const docsValid = computed(() => (docsEdit.value ?? []).every((d) => d.name.trim() && d.mimeType?.id))
const formValid = computed(() => !!form.value && Number.isInteger(form.value.expirationTimeframe)
  && form.value.expirationTimeframe >= 1 && form.value.expirationTimeframe <= 1000 && !!form.value.unit
  && form.value.instructions.length <= 2000)

async function load() {
  error.value = ''
  try {
    templates.value = await api.get<Template[]>('/v1/onboardingProcedureTemplates')
  } catch (e) {
    error.value = errorText(e)
  }
  await loadRules()
  loaded.value = true
}
async function loadRules() {
  rules.value = []
  if (!current.value) return
  try {
    rules.value = (await api.get<{ content: Rule[] }>(`/v1/onboardingProcedureTemplates/${current.value.id}/validationRules`)).content
  } catch (e) {
    error.value = errorText(e)
  }
}
onMounted(async () => {
  try { mimeTypes.value = (await api.get<Page<MimeType>>('/v1/mimeTypes?size=100&sort=value,ASC')).content } catch { /* shown on save */ }
  if (eidasEnabled) {
    try { eidasAttrs.value = await api.get<EidasAttribute[]>('/v1/eidasAttributes') } catch { /* eIDAS off in the API */ }
  }
  await load()
})

function resetEdits() {
  form.value = null
  creating.value = false
  docsEdit.value = null
  rulesEdit.value = null
  attrsEdit.value = null
  feedback.value = ''
  error.value = ''
}
async function selectType(t: string) {
  type.value = t
  section.value = 'documents'
  resetEdits()
  await loadRules()
}

function templateBody(t: Partial<Template>, docs: DocumentTemplate[], attrs: string[]) {
  const body: Record<string, unknown> = {
    participantType: { id: PARTICIPANT_IDS[type.value] },
    documentTemplates: docs.map((d) => {
      const o: Record<string, unknown> = { name: d.name.trim(), description: d.description ?? '', mandatory: d.mandatory, mimeType: { id: d.mimeType?.id }, type: d.type ?? 'UPLOAD' }
      if (d.id) o.id = d.id
      return o
    }),
    identityAttributes: attrs.map((code) => ({ code })),
    expirationTimeframe: t.expirationTimeframe,
    expirationTimeframeTimeUnit: t.expirationTimeframeTimeUnit,
  }
  if (t.description) body.description = t.description
  if (t.applicationInstructions?.trim()) body.applicationInstructions = t.applicationInstructions
  return body
}

async function save(body: Record<string, unknown>, done: string) {
  error.value = ''
  try {
    if (current.value) await api.put(`/v1/onboardingProcedureTemplates/${current.value.id}`, body)
    else await api.post('/v1/onboardingProcedureTemplates', body)
    const msg = done
    resetEdits()
    await load()
    feedback.value = msg
    return true
  } catch (e) {
    error.value = errorText(e)
    return false
  }
}

function startCreate() {
  resetEdits()
  creating.value = true
  form.value = { description: '', expirationTimeframe: 30, unit: 'DAY', instructions: '' }
  docsEdit.value = []
}
function startEditGeneral() {
  const t = current.value!
  resetEdits()
  form.value = { description: t.description ?? '', expirationTimeframe: t.expirationTimeframe, unit: t.expirationTimeframeTimeUnit, instructions: t.applicationInstructions ?? '' }
}
async function saveGeneral() {
  const f = form.value!
  const t = current.value
  const docs = creating.value ? docsEdit.value ?? [] : t!.documentTemplates
  const attrs = t ? t.identityAttributes.map((a) => a.code) : []
  await save(templateBody({ description: f.description.trim(), expirationTimeframe: f.expirationTimeframe, expirationTimeframeTimeUnit: f.unit, applicationInstructions: f.instructions }, docs, attrs),
    creating.value ? 'The onboarding procedure was created.' : 'The onboarding procedure was saved.')
}
async function deleteTemplate() {
  confirmDeleteTemplate.value = false
  try {
    await api.del(`/v1/onboardingProcedureTemplates/${current.value!.id}`)
    resetEdits()
    await load()
    feedback.value = 'The onboarding procedure was deleted.'
  } catch (e) {
    error.value = errorText(e)
  }
}

// Documents
function startEditDocs() {
  resetEdits()
  docsEdit.value = current.value!.documentTemplates.map((d) => ({ ...d, mimeType: d.mimeType ? { ...d.mimeType } : undefined }))
}
function addDoc(kind: 'UPLOAD' | 'EIDAS') {
  addDocMenu.value = false
  const pdf = mimeTypes.value.find((m) => m.value === 'application/pdf')
  docsEdit.value!.push(kind === 'EIDAS'
    ? { ...EIDAS_DOC, mandatory: false, type: 'EIDAS', mimeType: mimeTypes.value.find((m) => m.value === 'application/json') ?? pdf }
    : { name: '', description: '', mandatory: true, type: 'UPLOAD', mimeType: pdf })
}
function setMime(d: DocumentTemplate, id: string) {
  d.mimeType = mimeTypes.value.find((m) => m.id === id)
}
async function saveDocs() {
  const t = current.value
  if (!t) { await saveGeneral(); return }
  await save(templateBody(t, docsEdit.value!, t.identityAttributes.map((a) => a.code)), 'The documents were saved.')
}

// Rules (bulk PUT, D52)
function startEditRules() {
  resetEdits()
  rulesEdit.value = JSON.parse(JSON.stringify(rules.value))
}
function addRule(kind: string) {
  addRuleMenu.value = false
  rulesEdit.value!.push(newRule(kind, true, docsForRules.value))
}
async function saveRules() {
  error.value = ''
  try {
    const out = await api.put<{ content: Rule[] }>(`/v1/onboardingProcedureTemplates/${current.value!.id}/validationRules`,
      { content: rulesEdit.value!.map((r) => ruleBody(r, true)) })
    rules.value = out.content
    rulesEdit.value = null
    feedback.value = 'The rules were saved.'
  } catch (e) {
    error.value = errorText(e)
  }
}
function removeRule() {
  if (ruleToRemove.value !== null) rulesEdit.value!.splice(ruleToRemove.value, 1)
  ruleToRemove.value = null
}

// Identity attributes (SIMPL-8227)
function startEditAttrs() {
  resetEdits()
  attrsEdit.value = current.value!.identityAttributes.map((a) => a.code)
}
function addAttr() {
  for (const c of newAttr.value.split(',').map((x) => x.trim()).filter(Boolean)) {
    if (!attrsEdit.value!.includes(c)) attrsEdit.value!.push(c)
  }
  newAttr.value = ''
  addAttrOpen.value = false
}
async function saveAttrs() {
  error.value = ''
  try {
    await api.put(`/v1/onboardingProcedureTemplates/${current.value!.id}/identityAttributes`, attrsEdit.value!.map((code) => ({ code })))
    resetEdits()
    await load()
    feedback.value = 'The identity attributes were saved.'
  } catch (e) {
    error.value = errorText(e)
  }
}
</script>

<template>
  <section class="space-y-4">
    <div class="flex items-center justify-between">
      <h1 class="text-xl font-semibold">Onboarding procedures</h1>
      <RouterLink to="/onboarding/administration/management/mime-types" class="text-blue-700 underline">MIME types</RouterLink>
    </div>
    <nav class="flex flex-wrap gap-1" role="tablist" data-testid="type-tabs">
      <button v-for="(l, v) in PARTICIPANT" :key="v" :class="['tab', type === v && 'tab-active']" role="tab" :data-testid="`tab-${v}`" @click="selectType(v)">{{ l }}</button>
    </nav>
    <p v-if="feedback" class="success" data-testid="feedback">{{ feedback }}</p>
    <p v-if="error" class="error" data-testid="error">{{ error }}</p>

    <template v-if="loaded">
      <!-- No template yet: creation interface (SIMPL-4747/AC1, SIMPL-9746/AC1) -->
      <div v-if="!current && !creating" class="card space-y-2" data-testid="no-template">
        <h2 class="font-semibold">{{ PARTICIPANT[type] }}</h2>
        <p>No onboarding procedure is defined for this participant type.</p>
        <button class="btn btn-primary" data-testid="define-procedure" @click="startCreate">Define Onboarding Procedure</button>
      </div>

      <!-- General data: view or form -->
      <div v-if="form" class="card space-y-3" data-testid="template-form">
        <h2 class="font-semibold">{{ PARTICIPANT[type] }}</h2>
        <label class="block"><span class="label">Description</span><input v-model="form.description" class="field" maxlength="500" data-testid="template-description" /></label>
        <div class="flex gap-2">
          <label class="w-40"><span class="label">Expiration timeframe</span>
            <input v-model.number="form.expirationTimeframe" type="number" min="1" max="1000" step="1" class="field" data-testid="expiration-timeframe" /></label>
          <label class="w-40"><span class="label">Unit</span>
            <select v-model="form.unit" class="field" required data-testid="expiration-unit"><option v-for="(l, v) in UNIT" :key="v" :value="v">{{ l }}</option></select></label>
        </div>
        <label class="block"><span class="label">Application instructions</span>
          <textarea v-model="form.instructions" class="field h-28" maxlength="2000" data-testid="application-instructions"></textarea></label>
        <template v-if="creating">
          <h3 class="font-semibold">Documents</h3>
          <p v-if="docsEdit!.length === 0" class="text-slate-500">Add the documents the applicant must provide.</p>
        </template>
        <div v-if="!creating" class="flex justify-end gap-2">
          <button class="btn" @click="resetEdits">Cancel</button>
          <button class="btn btn-primary" :disabled="!formValid" data-testid="save-template" @click="saveGeneral">Save Changes</button>
        </div>
      </div>
      <div v-else-if="current" class="card space-y-1" data-testid="template-view">
        <div class="flex items-center justify-between">
          <h2 class="font-semibold" data-testid="template-type">{{ PARTICIPANT[type] }}</h2>
          <div class="flex gap-2">
            <button class="btn" data-testid="edit-template" @click="startEditGeneral">Edit</button>
            <button class="btn btn-danger" data-testid="delete-template" @click="confirmDeleteTemplate = true">Delete</button>
          </div>
        </div>
        <p v-if="current.description">{{ current.description }}</p>
        <p>Expiration timeframe: <span data-testid="template-expiration">{{ current.expirationTimeframe }} {{ UNIT[current.expirationTimeframeTimeUnit] }}</span></p>
        <div v-if="current.applicationInstructions" data-testid="template-instructions">
          <span class="label">Application instructions</span><p class="whitespace-pre-wrap">{{ current.applicationInstructions }}</p>
        </div>
      </div>

      <!-- Sections -->
      <template v-if="current || creating">
        <nav v-if="current" class="flex gap-1" role="tablist">
          <button :class="['tab', section === 'documents' && 'tab-active']" data-testid="section-documents" @click="section = 'documents'">Documents</button>
          <button :class="['tab', section === 'rules' && 'tab-active']" data-testid="section-rules" @click="section = 'rules'">Rules</button>
          <button :class="['tab', section === 'attributes' && 'tab-active']" data-testid="section-attributes" @click="section = 'attributes'">Identity Attributes</button>
        </nav>

        <!-- Documents (SIMPL-8887, 20516, 20517, 4747) -->
        <div v-if="section === 'documents' || creating" class="card space-y-3" data-testid="documents">
          <p v-if="docsEdit && !creating" class="notice" data-testid="instructions-warning">{{ INSTRUCTIONS_WARNING }}</p>
          <template v-if="!docsEdit">
            <ul class="space-y-1">
              <li v-for="d in current!.documentTemplates" :key="d.id" class="rounded border border-slate-200 p-2" data-testid="document-template">
                <span class="font-medium" data-testid="document-template-name">{{ d.name }}</span>
                <span class="ml-2 badge bg-slate-100">{{ DOC_TYPE[d.type ?? 'UPLOAD'] }}</span>
                <span v-if="d.mandatory" class="ml-1 text-xs text-red-700">mandatory</span>
                <p class="text-sm">{{ d.description }}</p>
                <p class="text-xs text-slate-500" data-testid="document-template-mime">{{ d.mimeType?.value }}</p>
              </li>
              <li v-if="current!.documentTemplates.length === 0" class="text-slate-500">No documents are defined.</li>
            </ul>
            <button class="btn" data-testid="edit-documents" @click="startEditDocs">Edit Documents</button>
          </template>
          <template v-else>
            <div v-for="(d, i) in docsEdit" :key="d.id ?? 'new' + i" class="grid grid-cols-1 gap-2 rounded border border-slate-200 p-2 md:grid-cols-5" data-testid="document-template-edit">
              <label><span class="label">Document Name</span><input v-model="d.name" class="field" maxlength="255" data-testid="document-name" /></label>
              <label class="md:col-span-2"><span class="label">Document Description</span><input v-model="d.description" class="field" maxlength="255" data-testid="document-description" /></label>
              <label><span class="label">MIME type</span>
                <select :value="d.mimeType?.id ?? ''" class="field" data-testid="document-mime" @change="setMime(d, ($event.target as HTMLSelectElement).value)">
                  <option value="" disabled>Select</option>
                  <option v-for="m in mimeTypes" :key="m.id" :value="m.id">{{ m.value }}</option>
                </select></label>
              <div class="flex items-end justify-between gap-2">
                <label class="text-sm"><input v-model="d.mandatory" type="checkbox" data-testid="document-mandatory" /> Mandatory</label>
                <span class="text-xs"><span class="label">Document Type</span><span data-testid="document-type">{{ d.type === 'EIDAS' ? 'eIDAS' : 'User Upload' }}</span></span>
                <button class="text-red-700" title="Delete document" aria-label="Delete document" data-testid="document-remove" @click="docsEdit!.splice(i, 1)">🗑</button>
              </div>
            </div>
            <div class="relative inline-block">
              <button class="btn" :disabled="docsEdit.length >= 50" data-testid="add-documents" @click="addDocMenu = !addDocMenu">Add Documents</button>
              <div v-if="addDocMenu" class="absolute z-10 mt-1 w-72 rounded border bg-white p-1 shadow" role="menu" data-testid="add-documents-menu">
                <button class="block w-full px-2 py-1 text-left hover:bg-slate-100" role="menuitem" data-testid="add-upload" @click="addDoc('UPLOAD')">User Upload</button>
                <template v-if="eidasEnabled">
                  <button class="block w-full px-2 py-1 text-left hover:bg-slate-100 disabled:text-slate-400" role="menuitem" :disabled="hasEidasDoc(docsEdit)" data-testid="add-eidas" @click="addDoc('EIDAS')">{{ hasEidasDoc(docsEdit) ? 'eIDAS Document' : 'eIDAS document' }}</button>
                  <p v-if="hasEidasDoc(docsEdit)" class="px-2 text-xs text-slate-600" data-testid="one-eidas-note">Only one eIDAS document is allowed for each onboarding procedure template</p>
                </template>
              </div>
            </div>
            <div class="flex justify-end gap-2">
              <button class="btn" @click="resetEdits">Cancel</button>
              <button class="btn btn-primary" :disabled="!docsValid || (creating && !formValid)" data-testid="save-documents" @click="saveDocs">Save Changes</button>
            </div>
          </template>
        </div>

        <!-- Rules (SIMPL-7923, 10511, 8500, 20250, 24262) -->
        <div v-if="section === 'rules' && current" class="card space-y-3" data-testid="rules">
          <p v-if="rulesEdit" class="notice" data-testid="instructions-warning">{{ INSTRUCTIONS_WARNING }}</p>
          <template v-if="!rulesEdit">
            <p v-if="rules.length === 0" data-testid="no-rules">No rules have been created</p>
            <RuleView v-for="r in rules" :key="r.id" :rule="r" :docs="docsForRules" />
            <p v-if="docsForRules.length === 0" class="notice" data-testid="rules-need-documents">Rules cannot be created before the procedure has at least one document.</p>
            <button v-else class="btn" data-testid="edit-rules" @click="startEditRules">Edit Rules</button>
          </template>
          <template v-else>
            <RuleEditor v-for="(r, i) in rulesEdit" :key="r.id ?? 'new' + i" :rule="r" :depth="1" :docs="docsForRules" :attrs="eidasAttrs" :eidas-enabled="eidasEnabled" @remove="ruleToRemove = i" />
            <div class="relative inline-block">
              <button class="btn" data-testid="add-rules" @click="addRuleMenu = !addRuleMenu">Add Rules</button>
              <div v-if="addRuleMenu" class="absolute z-10 mt-1 w-80 rounded border bg-white p-1 shadow" role="menu" data-testid="add-rules-menu">
                <button class="block w-full px-2 py-1 text-left hover:bg-slate-100" role="menuitem" data-testid="add-presence" @click="addRule('DOCUMENT_PRESENCE_CHECK')">Presence check</button>
                <button class="block w-full px-2 py-1 text-left hover:bg-slate-100" role="menuitem" data-testid="add-content" @click="addRule('DOCUMENT_CONTENT_CHECK')">Content check</button>
                <button class="block w-full px-2 py-1 text-left hover:bg-slate-100" role="menuitem" data-testid="add-composite" @click="addRule('COMPOSITE')">Composite</button>
                <template v-if="eidasEnabled">
                  <button class="block w-full px-2 py-1 text-left hover:bg-slate-100 disabled:text-slate-400" role="menuitem" :disabled="!hasEidasDoc(docsForRules)" data-testid="add-eidas-rule" @click="addRule('EIDAS')">eIDAS rule</button>
                  <p v-if="!hasEidasDoc(docsForRules)" class="px-2 text-xs text-slate-600" data-testid="eidas-rule-note">Please create an eIDAS document template to enable eIDAS rules</p>
                </template>
              </div>
            </div>
            <div class="flex justify-end gap-2">
              <button class="btn" @click="resetEdits">Cancel</button>
              <button class="btn btn-primary" :disabled="ruleErrorCount > 0" data-testid="save-rules" @click="saveRules">Save Changes</button>
            </div>
          </template>
        </div>

        <!-- Identity attributes (SIMPL-8227) -->
        <div v-if="section === 'attributes' && current" class="card space-y-3" data-testid="attributes">
          <template v-if="!attrsEdit">
            <ul class="flex flex-wrap gap-1"><li v-for="a in current.identityAttributes" :key="a.code" class="badge bg-slate-100" data-testid="attribute">{{ a.code }}</li></ul>
            <p v-if="current.identityAttributes.length === 0" class="text-slate-500">No identity attributes.</p>
            <button class="btn" data-testid="edit-attributes" @click="startEditAttrs">Edit Attributes</button>
          </template>
          <template v-else>
            <ul class="space-y-1">
              <li v-for="c in attrsEdit" :key="c" class="flex items-center justify-between rounded border border-slate-200 px-2 py-1" data-testid="attribute">
                <span>{{ c }}</span>
                <button class="text-red-700" title="Remove" aria-label="Remove" data-testid="attribute-remove" @click="attrsEdit = attrsEdit!.filter((x) => x !== c)">🗑</button>
              </li>
            </ul>
            <div class="flex gap-2">
              <button class="btn" data-testid="add-attribute" @click="addAttrOpen = true">Add Attribute</button>
              <button class="btn btn-primary" data-testid="save-attributes" @click="saveAttrs">SAVE</button>
              <button class="btn" @click="resetEdits">Cancel</button>
            </div>
          </template>
        </div>
      </template>
    </template>

    <Dialog :visible="addAttrOpen" modal header="Add Attribute" @update:visible="(v: boolean) => (addAttrOpen = v)">
      <label class="block"><span class="label">Identity attribute codes (comma separated)</span>
        <input v-model="newAttr" class="field" data-testid="add-attribute-input" /></label>
      <template #footer>
        <button class="btn" @click="addAttrOpen = false">Cancel</button>
        <button class="btn btn-primary" :disabled="!newAttr.trim()" data-testid="add-attribute-submit" @click="addAttr">Add</button>
      </template>
    </Dialog>
    <ConfirmDialog :visible="ruleToRemove !== null" title="Delete rule" confirm-label="Delete" danger @confirm="removeRule" @cancel="ruleToRemove = null">
      <p>Delete this rule? It is removed when you click Save Changes.</p>
    </ConfirmDialog>
    <ConfirmDialog :visible="confirmDeleteTemplate" title="Delete" confirm-label="Delete" danger @confirm="deleteTemplate" @cancel="confirmDeleteTemplate = false">
      <p>Delete the onboarding procedure for {{ PARTICIPANT[type] }}?</p>
    </ConfirmDialog>
  </section>
</template>
