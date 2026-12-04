<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api, errorText } from '../api'
import { fmtDate, RULE_TYPE_LABELS } from '../labels'
import type { Template } from '../types'
import ErrorBox from '../components/ErrorBox.vue'

interface Rule {
  id: string
  ruleType: string
  name: string
  description: string
  validSince: string
  validTo?: string
  active?: boolean
  required?: boolean
  forApproval?: boolean
  used?: boolean
  documentTemplate?: { name: string }
}
interface EidasAttribute {
  id: string
  friendlyName: string
  humanReadableName?: string
  personType?: string
}
const props = defineProps<{ id: string }>()
const base = `/v1/onboardingProcedureTemplates/${props.id}/validationRules`
const rules = ref<Rule[]>([])
const template = ref<Template>()
const eidasAttributes = ref<EidasAttribute[]>([])
const error = ref('')
const form = ref({
  ruleType: 'DOCUMENT_PRESENCE_CHECK',
  name: '',
  description: '',
  validSince: new Date().toISOString().slice(0, 16),
  validTo: '',
  active: true,
  required: true,
  forApproval: false,
  documentTemplateId: '',
  validationUri: '',
  eidasPersonType: 'NATURAL_PERSON',
  eidasAttributeId: '',
  eidasAttributeCondition: 'IS_PRESENT',
  eidasAttributeValue: '',
})
async function load() {
  try {
    rules.value = (await api<{ content: Rule[] }>('GET', base)).content
    template.value = await api<Template>('GET', `/v1/onboardingProcedureTemplates/${props.id}`)
    eidasAttributes.value = await api<EidasAttribute[]>('GET', '/v1/eidasAttributes')
  } catch (e) {
    error.value = errorText(e)
  }
}
async function create() {
  error.value = ''
  const f = form.value
  const body: Record<string, unknown> = {
    ruleType: f.ruleType,
    name: f.name,
    description: f.description,
    validSince: new Date(f.validSince).toISOString(),
    active: f.active,
    required: f.required,
    forApproval: f.forApproval,
    documentTemplate: { id: f.documentTemplateId },
  }
  if (f.validTo) body.validTo = new Date(f.validTo).toISOString()
  if (f.ruleType === 'DOCUMENT_CONTENT_CHECK') body.validationUri = f.validationUri
  if (f.ruleType === 'EIDAS') {
    body.eidasPersonType = f.eidasPersonType
    body.eidasAttribute = { id: f.eidasAttributeId }
    body.eidasAttributeCondition = f.eidasAttributeCondition
    if (f.eidasAttributeCondition === 'CONTAINS') body.eidasAttributeValue = f.eidasAttributeValue
  }
  try {
    await api('POST', base, body)
    await load()
  } catch (e) {
    error.value = errorText(e)
  }
}
async function remove(r: Rule) {
  error.value = ''
  try {
    await api('DELETE', `${base}/${r.id}`)
    await load()
  } catch (e) {
    error.value = errorText(e)
  }
}
onMounted(load)
</script>
<template>
  <div>
    <RouterLink to="/onboarding/administration/templates" class="text-sm text-blue-700 underline"
      >Back to templates</RouterLink
    >
    <h1 class="mb-4 text-xl font-semibold">Validation rules: {{ template?.participantType?.label }}</h1>
    <ErrorBox :message="error" />
    <table class="tbl card" data-testid="rule-table">
      <thead>
        <tr>
          <th>Name</th>
          <th>Rule type</th>
          <th>Document</th>
          <th>Required</th>
          <th>Auto approval</th>
          <th>Enabled</th>
          <th>Valid from</th>
          <th>Valid to</th>
          <th></th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="r in rules" :key="r.id" data-testid="rule-row">
          <td>{{ r.name }}</td>
          <td>{{ RULE_TYPE_LABELS[r.ruleType] }}</td>
          <td>{{ r.documentTemplate?.name }}</td>
          <td>{{ r.required ? 'Yes' : 'No' }}</td>
          <td>{{ r.forApproval ? 'Yes' : 'No' }}</td>
          <td>{{ r.active ? 'Yes' : 'No' }}</td>
          <td>{{ fmtDate(r.validSince) }}</td>
          <td>{{ fmtDate(r.validTo) }}</td>
          <td><button class="btn-danger" data-testid="rule-delete" @click="remove(r)">Delete</button></td>
        </tr>
        <tr v-if="!rules.length">
          <td colspan="9" class="text-slate-600">No validation rules.</td>
        </tr>
      </tbody>
    </table>
    <form class="card flex flex-wrap items-end gap-3" @submit.prevent="create">
      <h2 class="w-full font-semibold">New validation rule</h2>
      <span
        ><label class="label">Rule type</label>
        <select v-model="form.ruleType" class="input" data-testid="rule-type">
          <option value="DOCUMENT_PRESENCE_CHECK">Presence check</option>
          <option value="DOCUMENT_CONTENT_CHECK">Content check</option>
          <option value="EIDAS">eIDAS</option>
        </select></span
      >
      <span
        ><label class="label">Name</label
        ><input v-model="form.name" class="input" maxlength="255" required data-testid="rule-name"
      /></span>
      <span
        ><label class="label">Description</label
        ><input v-model="form.description" class="input" maxlength="500" data-testid="rule-description"
      /></span>
      <span
        ><label class="label">Document</label>
        <select v-model="form.documentTemplateId" class="input" required data-testid="rule-document">
          <option v-for="d in template?.documentTemplates ?? []" :key="d.id" :value="d.id">
            {{ d.name }}
          </option>
        </select></span
      >
      <span
        ><label class="label">Valid from</label
        ><input v-model="form.validSince" type="datetime-local" class="input" required
      /></span>
      <span
        ><label class="label">Valid to</label
        ><input v-model="form.validTo" type="datetime-local" class="input"
      /></span>
      <span v-if="form.ruleType === 'DOCUMENT_CONTENT_CHECK'"
        ><label class="label">Validation URI</label
        ><input v-model="form.validationUri" class="input" placeholder="https://" data-testid="rule-uri"
      /></span>
      <template v-if="form.ruleType === 'EIDAS'">
        <span
          ><label class="label">eIDAS person type</label
          ><select v-model="form.eidasPersonType" class="input">
            <option value="NATURAL_PERSON">Natural person</option>
            <option value="LEGAL_PERSON">Legal person</option>
          </select></span
        >
        <span
          ><label class="label">eIDAS attribute</label
          ><select v-model="form.eidasAttributeId" class="input" data-testid="rule-eidas-attribute">
            <option
              v-for="a in eidasAttributes.filter((x) => x.personType === form.eidasPersonType)"
              :key="a.id"
              :value="a.id"
            >
              {{ a.humanReadableName ?? a.friendlyName }}
            </option>
          </select></span
        >
        <span
          ><label class="label">Condition</label
          ><select v-model="form.eidasAttributeCondition" class="input">
            <option value="IS_PRESENT">Is present</option>
            <option value="CONTAINS">Contains</option>
          </select></span
        >
        <span v-if="form.eidasAttributeCondition === 'CONTAINS'"
          ><label class="label">Value</label><input v-model="form.eidasAttributeValue" class="input"
        /></span>
      </template>
      <label class="flex items-center gap-1 text-sm"
        ><input v-model="form.required" type="checkbox" /> Required</label
      >
      <label class="flex items-center gap-1 text-sm"
        ><input v-model="form.forApproval" type="checkbox" /> Auto approval</label
      >
      <label class="flex items-center gap-1 text-sm"
        ><input v-model="form.active" type="checkbox" /> Enabled</label
      >
      <button type="submit" class="btn-primary" data-testid="rule-save">Create rule</button>
    </form>
  </div>
</template>
