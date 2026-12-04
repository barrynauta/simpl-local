<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api, errorText } from '../api'
import { DOC_TYPE_LABELS, UNIT_LABELS } from '../labels'
import type { MimeType, Page, Ref, Template } from '../types'
import ErrorBox from '../components/ErrorBox.vue'

interface DocRow {
  id?: string
  name: string
  description: string
  mandatory: boolean
  mimeTypeId: string
  type: string
}
const props = defineProps<{ id?: string }>()
const router = useRouter()
const error = ref('')
const types = ref<Ref[]>([])
const mimeTypes = ref<MimeType[]>([])
const participantTypeId = ref('')
const description = ref('')
const instructions = ref('')
const timeframe = ref(30)
const unit = ref('DAY')
const attributes = ref('')
const docs = ref<DocRow[]>([])

onMounted(async () => {
  try {
    types.value = await api<Ref[]>('GET', '/v1/participantTypes')
    mimeTypes.value = (await api<Page<MimeType>>('GET', '/v1/mimeTypes?page=0&size=100')).content
    if (props.id) {
      const t = await api<Template>('GET', `/v1/onboardingProcedureTemplates/${props.id}`)
      participantTypeId.value = t.participantType.id
      description.value = t.description
      instructions.value = t.applicationInstructions ?? ''
      timeframe.value = t.expirationTimeframe
      unit.value = t.expirationTimeframeTimeUnit
      attributes.value = t.identityAttributes.map((a) => a.code).join(', ')
      docs.value = t.documentTemplates.map((d) => ({
        id: d.id,
        name: d.name,
        description: d.description,
        mandatory: d.mandatory,
        mimeTypeId: d.mimeType.id,
        type: d.type ?? 'UPLOAD',
      }))
    }
  } catch (e) {
    error.value = errorText(e)
  }
})
const addDoc = () =>
  docs.value.push({
    name: '',
    description: '',
    mandatory: true,
    mimeTypeId: mimeTypes.value[0]?.id ?? '',
    type: 'UPLOAD',
  })
async function save() {
  error.value = ''
  const body = {
    participantType: { id: participantTypeId.value },
    description: description.value,
    applicationInstructions: instructions.value,
    expirationTimeframe: Number(timeframe.value),
    expirationTimeframeTimeUnit: unit.value,
    identityAttributes: attributes.value
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean)
      .map((code) => ({ code })),
    documentTemplates: docs.value.map((d) => ({
      ...(d.id ? { id: d.id } : {}),
      name: d.name,
      description: d.description,
      mandatory: d.mandatory,
      mimeType: { id: d.mimeTypeId },
      type: d.type,
    })),
  }
  try {
    if (props.id) await api('PUT', `/v1/onboardingProcedureTemplates/${props.id}`, body)
    else await api('POST', '/v1/onboardingProcedureTemplates', body)
    await router.push('/onboarding/administration/templates')
  } catch (e) {
    error.value = errorText(e)
  }
}
</script>
<template>
  <div class="card">
    <h1 class="mb-4 text-xl font-semibold">{{ id ? 'Edit' : 'New' }} onboarding procedure template</h1>
    <ErrorBox :message="error" />
    <form class="flex flex-col gap-3" @submit.prevent="save">
      <div>
        <label class="label" for="t-type">Participant type</label>
        <select
          id="t-type"
          v-model="participantTypeId"
          class="input"
          required
          data-testid="template-participant-type"
        >
          <option disabled value="">Choose</option>
          <option v-for="t in types" :key="t.id" :value="t.id">{{ t.label }}</option>
        </select>
      </div>
      <div>
        <label class="label" for="t-desc">Description</label
        ><input
          id="t-desc"
          v-model="description"
          class="input w-full"
          maxlength="255"
          data-testid="template-description"
        />
      </div>
      <div>
        <label class="label" for="t-instr">Application instructions</label
        ><textarea
          id="t-instr"
          v-model="instructions"
          class="input w-full"
          rows="3"
          maxlength="2000"
          data-testid="template-instructions"
        />
      </div>
      <div class="flex items-end gap-2">
        <span
          ><label class="label" for="t-tf">Expiration timeframe</label
          ><input
            id="t-tf"
            v-model.number="timeframe"
            type="number"
            min="1"
            max="1000"
            class="input w-24"
            data-testid="template-timeframe"
        /></span>
        <select v-model="unit" class="input" data-testid="template-timeframe-unit">
          <option v-for="(l, u) in UNIT_LABELS" :key="u" :value="u">{{ l }}</option>
        </select>
      </div>
      <div>
        <label class="label" for="t-attrs">Identity attributes (codes, separated by commas)</label
        ><input
          id="t-attrs"
          v-model="attributes"
          class="input w-full"
          data-testid="template-identity-attributes"
        />
      </div>
      <div>
        <h2 class="mb-2 font-semibold">Document templates</h2>
        <div
          v-for="(d, i) in docs"
          :key="i"
          class="mb-2 flex flex-wrap items-end gap-2"
          data-testid="document-template-row"
        >
          <span
            ><label class="label">Name</label
            ><input v-model="d.name" class="input" maxlength="50" data-testid="document-template-name"
          /></span>
          <span
            ><label class="label">Description</label
            ><input
              v-model="d.description"
              class="input"
              maxlength="255"
              data-testid="document-template-description"
          /></span>
          <span
            ><label class="label">MIME type</label
            ><select v-model="d.mimeTypeId" class="input">
              <option v-for="m in mimeTypes" :key="m.id" :value="m.id">{{ m.value }}</option>
            </select></span
          >
          <span
            ><label class="label">Document type</label
            ><select v-model="d.type" class="input">
              <option v-for="(l, v) in DOC_TYPE_LABELS" :key="v" :value="v">{{ l }}</option>
            </select></span
          >
          <label class="flex items-center gap-1 text-sm"
            ><input v-model="d.mandatory" type="checkbox" /> Mandatory</label
          >
          <button type="button" class="btn" @click="docs.splice(i, 1)">Remove</button>
        </div>
        <button type="button" class="btn" data-testid="document-template-add" @click="addDoc">
          Add document template
        </button>
      </div>
      <div><button type="submit" class="btn-primary" data-testid="template-save">Save</button></div>
    </form>
  </div>
</template>
