<script setup lang="ts">
import { ref } from 'vue'
import { api, errorText, fileToBase64 } from '../api'
import { DOC_TYPE_LABELS } from '../labels'
import type { Doc } from '../types'
import ErrorBox from './ErrorBox.vue'

const props = defineProps<{ requestId: string; documents: Doc[]; canEdit: boolean }>()
const emit = defineEmits<{ changed: [] }>()
const error = ref('')
const attributes = ref<
  Record<string, { friendlyName?: string; humanReadableName?: string; value?: string }[]>
>({})

async function run(action: () => Promise<unknown>) {
  error.value = ''
  try {
    await action()
    emit('changed')
  } catch (e) {
    error.value = errorText(e)
  }
}
async function upload(doc: Doc, event: Event) {
  const file = (event.target as HTMLInputElement).files?.[0]
  if (!file) return
  const content = await fileToBase64(file)
  await run(() =>
    api('PATCH', `/v1/onboardingRequests/${props.requestId}/documents`, {
      id: doc.id,
      filename: file.name,
      content,
    }),
  )
}
const remove = (doc: Doc) =>
  run(() => api('DELETE', `/v1/onboardingRequests/${props.requestId}/documents/${doc.id}`))
const fetchEidas = (doc: Doc) =>
  run(() => api('POST', `/v1/onboardingRequests/${props.requestId}/documents/${doc.id}/eidasAttributes`))
async function showEidas(doc: Doc) {
  error.value = ''
  try {
    attributes.value[doc.id] = await api(
      'GET',
      `/v1/onboardingRequests/${props.requestId}/documents/${doc.id}/eidasAttributes`,
    )
  } catch (e) {
    error.value = errorText(e)
  }
}
async function download(doc: Doc) {
  error.value = ''
  try {
    const full = await api<{ content?: string; filename?: string }>(
      'GET',
      `/v1/onboardingRequests/${props.requestId}/documents/${doc.id}`,
    )
    if (!full.content) return
    const bytes = Uint8Array.from(atob(full.content), (ch) => ch.charCodeAt(0))
    const url = URL.createObjectURL(
      new Blob([bytes], { type: doc.mimeType?.value ?? 'application/octet-stream' }),
    )
    const a = document.createElement('a')
    a.href = url
    a.download = full.filename ?? 'document'
    a.click()
    URL.revokeObjectURL(url)
  } catch (e) {
    error.value = errorText(e)
  }
}
</script>
<template>
  <section class="card" data-testid="documents">
    <h2 class="mb-2 font-semibold">Documents</h2>
    <ErrorBox :message="error" />
    <table class="tbl">
      <thead>
        <tr>
          <th>Document</th>
          <th>Type</th>
          <th>Mandatory</th>
          <th>File</th>
          <th>Rule executions</th>
          <th>Actions</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="d in documents" :key="d.id" data-testid="document-row">
          <td>
            {{ d.documentTemplate?.name ?? d.description }}
            <div class="text-xs text-slate-600">{{ d.documentTemplate?.description ?? '' }}</div>
          </td>
          <td>
            {{ DOC_TYPE_LABELS[d.type ?? 'UPLOAD'] }}
            <div class="text-xs">{{ d.mimeType?.value }}</div>
          </td>
          <td>{{ d.mandatory ? 'Yes' : 'No' }}</td>
          <td>
            <span v-if="d.hasContent">{{ d.filename ?? 'present' }}</span><span v-else class="text-slate-500"
              >No content</span
            >
          </td>
          <td>
            <div v-for="x in d.ruleExecutions ?? []" :key="x.id" class="text-xs">
              {{ x.name }}: {{ x.status }}
              <span v-for="(r, i) in x.remarks ?? []" :key="i" class="block text-slate-600">{{
                r.message
              }}</span>
            </div>
          </td>
          <td class="flex flex-col gap-1">
            <template v-if="d.type === 'EIDAS'">
              <button v-if="canEdit" class="btn" data-testid="eidas-fetch" @click="fetchEidas(d)">
                Fetch eIDAS attributes
              </button>
              <button v-if="d.hasContent" class="btn" data-testid="eidas-show" @click="showEidas(d)">
                Show eIDAS attributes
              </button>
              <ul v-if="attributes[d.id]" class="text-xs" data-testid="eidas-attributes">
                <li v-for="(a, i) in attributes[d.id]" :key="i">
                  {{ a.humanReadableName ?? a.friendlyName }}: {{ a.value }}
                </li>
              </ul>
            </template>
            <template v-else>
              <label v-if="canEdit" class="btn cursor-pointer text-center">
                Upload
                <input type="file" class="hidden" data-testid="document-upload" @change="upload(d, $event)" />
              </label>
              <button v-if="d.hasContent" class="btn" data-testid="document-download" @click="download(d)">
                Download
              </button>
            </template>
            <button
              v-if="canEdit && d.hasContent"
              class="btn"
              data-testid="document-delete"
              @click="remove(d)"
            >
              Delete content
            </button>
          </td>
        </tr>
      </tbody>
    </table>
  </section>
</template>
