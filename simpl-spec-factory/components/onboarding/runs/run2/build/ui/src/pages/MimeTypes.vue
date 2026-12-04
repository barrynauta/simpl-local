<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api, errorText, type MimeType, type Page } from '../api'
import ConfirmDialog from '../components/ConfirmDialog.vue'

// D27, D63: the managed MIME type list (no UI story; layout is our own, see DEVIATIONS C21).
const rows = ref<MimeType[]>([])
const pages = ref(0)
const page = ref(0)
const error = ref('')
const feedback = ref('')
const editing = ref<MimeType | null>(null)
const value = ref('')
const description = ref('')
const supported = ref<string[]>([])
const toDelete = ref<MimeType | null>(null)

async function load() {
  error.value = ''
  try {
    const p = await api.get<Page<MimeType>>(`/v1/mimeTypes?page=${page.value}&size=20&sort=value,ASC`)
    rows.value = p.content
    pages.value = p.page.totalPages
  } catch (e) {
    error.value = errorText(e)
  }
}
onMounted(async () => {
  await load()
  try { supported.value = await api.get<string[]>('/v1/mimeTypes/supported') } catch { /* free text */ }
})
function startNew() { editing.value = { id: '', value: '' }; value.value = ''; description.value = '' }
function startEdit(m: MimeType) { editing.value = m; value.value = m.value; description.value = m.description ?? '' }
async function save() {
  error.value = ''
  const body: Record<string, string> = { value: value.value.trim() }
  if (description.value.trim()) body.description = description.value.trim()
  try {
    if (editing.value!.id) await api.put(`/v1/mimeTypes/${editing.value!.id}`, { id: editing.value!.id, ...body })
    else await api.post('/v1/mimeTypes', body)
    editing.value = null
    feedback.value = 'The MIME type was saved.'
    await load()
  } catch (e) {
    error.value = errorText(e)
  }
}
async function remove() {
  const m = toDelete.value!
  toDelete.value = null
  try {
    await api.del(`/v1/mimeTypes/${m.id}`)
    feedback.value = 'The MIME type was deleted.'
    await load()
  } catch (e) {
    error.value = errorText(e)
  }
}
</script>

<template>
  <section class="space-y-4">
    <div class="flex items-center justify-between">
      <h1 class="text-xl font-semibold">MIME types</h1>
      <button class="btn btn-primary" data-testid="new-mime-type" @click="startNew">New MIME type</button>
    </div>
    <p v-if="feedback" class="success">{{ feedback }}</p>
    <p v-if="error" class="error" data-testid="error">{{ error }}</p>
    <div v-if="editing" class="card grid grid-cols-1 gap-2 md:grid-cols-3" data-testid="mime-form">
      <label><span class="label">Value</span><input v-model="value" class="field" list="supported" maxlength="255" data-testid="mime-value" />
        <datalist id="supported"><option v-for="s in supported" :key="s" :value="s" /></datalist></label>
      <label><span class="label">Description</span><input v-model="description" class="field" maxlength="255" data-testid="mime-description" /></label>
      <div class="flex items-end gap-2">
        <button class="btn" @click="editing = null">Cancel</button>
        <button class="btn btn-primary" :disabled="!value.trim() || !description.trim()" data-testid="mime-save" @click="save">Save</button>
      </div>
    </div>
    <table class="tbl card" data-testid="mime-table">
      <thead><tr><th>Value</th><th>Description</th><th>Actions</th></tr></thead>
      <tbody>
        <tr v-for="m in rows" :key="m.id" data-testid="mime-row">
          <td>{{ m.value }}</td><td>{{ m.description }}</td>
          <td class="space-x-2"><button class="btn" @click="startEdit(m)">Edit</button><button class="btn btn-danger" @click="toDelete = m">Delete</button></td>
        </tr>
      </tbody>
    </table>
    <div class="flex items-center gap-2 text-sm">
      <button class="btn" :disabled="page === 0" @click="page--; load()">Previous</button>
      <span>Page {{ page + 1 }} of {{ Math.max(pages, 1) }}</span>
      <button class="btn" :disabled="page + 1 >= pages" @click="page++; load()">Next</button>
    </div>
    <ConfirmDialog :visible="!!toDelete" title="Delete" confirm-label="Delete" danger @confirm="remove" @cancel="toDelete = null">
      <p>Delete the MIME type {{ toDelete?.value }}?</p>
    </ConfirmDialog>
  </section>
</template>
