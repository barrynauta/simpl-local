<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api, errorText } from '../api'
import type { MimeType, Page } from '../types'
import ErrorBox from '../components/ErrorBox.vue'

const rows = ref<MimeType[]>([])
const error = ref('')
const value = ref('')
const description = ref('')
const editing = ref<string>('')
const editDescription = ref('')
async function load() {
  try {
    rows.value = (await api<Page<MimeType>>('GET', '/v1/mimeTypes?page=0&size=100')).content
  } catch (e) {
    error.value = errorText(e)
  }
}
async function act(action: () => Promise<unknown>) {
  error.value = ''
  try {
    await action()
    await load()
  } catch (e) {
    error.value = errorText(e)
  }
}
const create = () =>
  act(async () => {
    await api('POST', '/v1/mimeTypes', { value: value.value.trim(), description: description.value.trim() })
    value.value = ''
    description.value = ''
  })
const startEdit = (m: MimeType) => {
  editing.value = m.id
  editDescription.value = m.description ?? ''
}
const saveEdit = (m: MimeType) =>
  act(async () => {
    await api('PUT', `/v1/mimeTypes/${m.id}`, { value: m.value, description: editDescription.value.trim() })
    editing.value = ''
  })
const remove = (m: MimeType) => act(() => api('DELETE', `/v1/mimeTypes/${m.id}`))
onMounted(load)
</script>
<template>
  <div>
    <h1 class="mb-4 text-xl font-semibold">MIME types</h1>
    <ErrorBox :message="error" />
    <table class="tbl card" data-testid="mime-type-table">
      <thead>
        <tr>
          <th>Value</th>
          <th>Description</th>
          <th>Actions</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="m in rows" :key="m.id" data-testid="mime-type-row">
          <td>{{ m.value }}</td>
          <td>
            <input
              v-if="editing === m.id"
              v-model="editDescription"
              class="input"
              maxlength="255"
              data-testid="mime-type-edit-description"
            />
            <span v-else>{{ m.description }}</span>
          </td>
          <td class="flex gap-2">
            <button v-if="editing === m.id" class="btn" data-testid="mime-type-save" @click="saveEdit(m)">
              Save
            </button>
            <button v-else class="btn" data-testid="mime-type-edit" @click="startEdit(m)">Edit</button>
            <button class="btn-danger" data-testid="mime-type-delete" @click="remove(m)">Delete</button>
          </td>
        </tr>
      </tbody>
    </table>
    <form class="card flex flex-wrap items-end gap-3" @submit.prevent="create">
      <span
        ><label class="label" for="m-value">Value</label
        ><input
          id="m-value"
          v-model="value"
          class="input"
          placeholder="application/pdf"
          maxlength="255"
          required
          data-testid="mime-type-value"
      /></span>
      <span
        ><label class="label" for="m-desc">Description</label
        ><input
          id="m-desc"
          v-model="description"
          class="input"
          maxlength="255"
          required
          data-testid="mime-type-description"
      /></span>
      <button type="submit" class="btn-primary" data-testid="mime-type-create">Add MIME type</button>
    </form>
  </div>
</template>
