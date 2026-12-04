<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api, errorText } from '../api'
import { UNIT_LABELS } from '../labels'
import type { Template } from '../types'
import ErrorBox from '../components/ErrorBox.vue'

const rows = ref<Template[]>([])
const error = ref('')
async function load() {
  try {
    rows.value = await api<Template[]>('GET', '/v1/onboardingProcedureTemplates')
  } catch (e) {
    error.value = errorText(e)
  }
}
async function remove(t: Template) {
  error.value = ''
  try {
    await api('DELETE', `/v1/onboardingProcedureTemplates/${t.id}`)
    await load()
  } catch (e) {
    error.value = errorText(e)
  }
}
onMounted(load)
</script>
<template>
  <div>
    <div class="mb-4 flex items-center">
      <h1 class="text-xl font-semibold">Onboarding procedure templates</h1>
      <RouterLink
        to="/onboarding/administration/templates/new"
        class="btn-primary ml-auto"
        data-testid="template-create"
        >New template</RouterLink
      >
    </div>
    <ErrorBox :message="error" />
    <table class="tbl card" data-testid="template-table">
      <thead>
        <tr>
          <th>Participant type</th>
          <th>Description</th>
          <th>Documents</th>
          <th>Expiration timeframe</th>
          <th>Actions</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="t in rows" :key="t.id" data-testid="template-row">
          <td>{{ t.participantType?.label }}</td>
          <td>{{ t.description }}</td>
          <td>{{ t.documentTemplates?.length ?? 0 }}</td>
          <td>{{ t.expirationTimeframe }} {{ UNIT_LABELS[t.expirationTimeframeTimeUnit] }}</td>
          <td class="flex gap-2">
            <RouterLink
              class="btn"
              :to="`/onboarding/administration/templates/${t.id}`"
              data-testid="template-edit"
              >Edit</RouterLink
            >
            <RouterLink
              class="btn"
              :to="`/onboarding/administration/templates/${t.id}/rules`"
              data-testid="template-rules"
              >Validation rules</RouterLink
            >
            <button class="btn-danger" data-testid="template-delete" @click="remove(t)">Delete</button>
          </td>
        </tr>
        <tr v-if="!rows.length">
          <td colspan="5" class="text-slate-600">No templates.</td>
        </tr>
      </tbody>
    </table>
  </div>
</template>
