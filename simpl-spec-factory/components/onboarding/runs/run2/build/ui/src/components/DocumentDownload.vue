<script setup lang="ts">
import { ref } from 'vue'
import { api, errorText, type Doc } from '../api'

// Downloads the stored bytes with the original file name and MIME type (SIMPL-4653, SIMPL-4652).
const props = defineProps<{ requestId: string; doc: Doc }>()
const error = ref('')

async function download() {
  error.value = ''
  try {
    const d = await api.get<Doc>(`/v1/onboardingRequests/${props.requestId}/documents/${props.doc.id}`)
    const bytes = Uint8Array.from(atob(d.content ?? ''), (c) => c.charCodeAt(0))
    const blob = new Blob([bytes], { type: d.mimeType?.value ?? 'application/octet-stream' })
    const a = document.createElement('a')
    a.href = URL.createObjectURL(blob)
    a.download = d.filename ?? 'document'
    a.click()
    URL.revokeObjectURL(a.href)
  } catch (e) {
    error.value = errorText(e)
  }
}
</script>

<template>
  <span>
    <button class="btn" data-testid="document-download" @click="download">Download</button>
    <span v-if="error" class="error ml-2">{{ error }}</span>
  </span>
</template>
