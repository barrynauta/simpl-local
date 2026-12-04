<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api, errorText } from '../api'
import { fmtDate, STATUSES, STATUS_LABELS } from '../labels'
import type { OnboardingRequest, Page } from '../types'
import StatusLabel from '../components/StatusLabel.vue'
import ErrorBox from '../components/ErrorBox.vue'

const rows = ref<OnboardingRequest[]>([])
const page = ref(0)
const totalPages = ref(0)
const organization = ref('')
const email = ref('')
const status = ref('')
const error = ref('')
async function load() {
  error.value = ''
  const q = new URLSearchParams({
    page: String(page.value),
    size: '20',
    sort: 'lastStatusUpdateTimestamp,desc',
  })
  if (organization.value.trim()) q.set('organization', organization.value.trim())
  if (email.value.trim()) q.set('email', email.value.trim())
  if (status.value) q.set('status', status.value)
  try {
    const res = await api<Page<OnboardingRequest>>('GET', `/v1/onboardingRequests?${q}`)
    rows.value = res.content
    totalPages.value = res.page.totalPages
  } catch (e) {
    error.value = errorText(e)
  }
}
function search() {
  page.value = 0
  load()
}
function go(delta: number) {
  page.value += delta
  load()
}
onMounted(load)
</script>
<template>
  <div>
    <h1 class="mb-4 text-xl font-semibold">Onboarding requests</h1>
    <form class="card flex flex-wrap items-end gap-3" @submit.prevent="search">
      <div>
        <label class="label" for="f-org">Organisation name</label
        ><input id="f-org" v-model="organization" class="input" data-testid="filter-organization" />
      </div>
      <div>
        <label class="label" for="f-email">Applicant email</label
        ><input id="f-email" v-model="email" class="input" data-testid="filter-email" />
      </div>
      <div>
        <label class="label" for="f-status">Status</label>
        <select id="f-status" v-model="status" class="input" data-testid="filter-status">
          <option value="">All</option>
          <option v-for="s in STATUSES" :key="s" :value="s">{{ STATUS_LABELS[s] }}</option>
        </select>
      </div>
      <button type="submit" class="btn-primary" data-testid="filter-apply">Search</button>
    </form>
    <ErrorBox :message="error" />
    <table class="tbl card" data-testid="request-table">
      <thead>
        <tr>
          <th>Organisation name</th>
          <th>Applicant email</th>
          <th>Participant type</th>
          <th>Status</th>
          <th>Request date</th>
          <th>Last update date</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="r in rows" :key="r.id" data-testid="request-row">
          <td>
            <RouterLink
              class="text-blue-700 underline"
              :to="`/onboarding/management/onboarding-requests/${r.id}`"
              >{{ r.organization }}</RouterLink
            >
          </td>
          <td>{{ r.applicant?.email }}</td>
          <td>{{ r.participantType?.label }}</td>
          <td><StatusLabel :value="r.status?.value" /></td>
          <td>{{ fmtDate(r.creationTimestamp) }}</td>
          <td>{{ fmtDate(r.lastStatusUpdateTimestamp) }}</td>
        </tr>
        <tr v-if="!rows.length">
          <td colspan="6" class="text-slate-600">No onboarding requests found.</td>
        </tr>
      </tbody>
    </table>
    <div class="flex items-center gap-2 text-sm">
      <button class="btn" :disabled="page === 0" data-testid="page-prev" @click="go(-1)">Previous</button>
      <span>Page {{ page + 1 }} of {{ Math.max(totalPages, 1) }}</span>
      <button class="btn" :disabled="page + 1 >= totalPages" data-testid="page-next" @click="go(1)">
        Next
      </button>
    </div>
  </div>
</template>
