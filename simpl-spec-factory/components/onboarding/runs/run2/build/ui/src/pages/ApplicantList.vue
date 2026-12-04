<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { api, errorText, type OnboardingRequest, type Page } from '../api'
import { STATUS, PARTICIPANT, fmt, hasRequestedDocuments } from '../labels'
import StatusLabel from '../components/StatusLabel.vue'

// SIMPL-22676: the applicant's own requests, filters, sorting and paging.
const rows = ref<OnboardingRequest[]>([])
const total = ref(0)
const pages = ref(0)
const page = ref(0)
const size = 10
const status = ref('')
const organization = ref('')
const sort = ref('creationTimestamp,DESC')
const loaded = ref(false)
const error = ref('')

async function load() {
  error.value = ''
  const q = new URLSearchParams({ page: String(page.value), size: String(size), sort: sort.value })
  if (status.value) q.set('status', status.value)
  if (organization.value.trim()) q.set('organization', organization.value.trim())
  try {
    const p = await api.get<Page<OnboardingRequest>>(`/v1/onboardingRequests?${q}`)
    rows.value = p.content
    total.value = p.page.totalElements
    pages.value = p.page.totalPages
  } catch (e) {
    error.value = errorText(e)
  }
  loaded.value = true
}
watch([status, organization, sort], () => { page.value = 0; load() })
onMounted(load)
</script>

<template>
  <section class="space-y-4">
    <div class="flex items-center justify-between">
      <h1 class="text-xl font-semibold">My onboarding requests</h1>
      <RouterLink v-if="total > 0 || status || organization" class="btn btn-primary" to="/onboarding/application/create-onboarding-request" data-testid="new-request">New onboarding request</RouterLink>
    </div>
    <p v-if="error" class="error">{{ error }}</p>
    <div v-if="loaded && total === 0 && !status && !organization" class="card space-y-3" data-testid="empty-state">
      <p>There are no onboarding requests currently available for this profile. To start a request click the button below and fill in the required info.</p>
      <RouterLink class="btn btn-primary" to="/onboarding/application/create-onboarding-request" data-testid="create-first">Create onboarding request</RouterLink>
    </div>
    <template v-else-if="loaded">
      <div class="card grid grid-cols-1 gap-3 md:grid-cols-3" data-testid="filters">
        <label><span class="label">Request Status</span>
          <select v-model="status" class="field" data-testid="filter-status">
            <option value="">All</option>
            <option v-for="(l, v) in STATUS" :key="v" :value="v">{{ l }}</option>
          </select></label>
        <label><span class="label">Organisation name</span>
          <input v-model.lazy="organization" class="field" data-testid="filter-organization" /></label>
        <label><span class="label">Sort by</span>
          <select v-model="sort" class="field" data-testid="sort">
            <option value="organization,ASC">Organisation Name (A to Z)</option>
            <option value="organization,DESC">Organisation Name (Z to A)</option>
            <option value="creationTimestamp,DESC">Request Date (newest first)</option>
            <option value="creationTimestamp,ASC">Request Date (oldest first)</option>
            <option value="lastStatusUpdateTimestamp,DESC">Last change date (newest first)</option>
            <option value="lastStatusUpdateTimestamp,ASC">Last change date (oldest first)</option>
          </select></label>
      </div>
      <table class="tbl card" data-testid="request-table">
        <thead><tr><th>Request Status</th><th>Organisation Name</th><th>Participant Type</th><th>Request Date</th><th>Last change date</th><th>Actions</th></tr></thead>
        <tbody>
          <tr v-for="r in rows" :key="r.id" data-testid="request-row">
            <td><StatusLabel :status="r.status.value!" :requested="hasRequestedDocuments(r)" /></td>
            <td>{{ r.organization }}</td>
            <td>{{ PARTICIPANT[r.participantType.value!] }}</td>
            <td>{{ fmt(r.creationTimestamp) }}</td>
            <td>{{ fmt(r.lastStatusUpdateTimestamp) }}</td>
            <td><RouterLink :to="`/onboarding/application/onboarding-requests/${r.id}`" title="View" aria-label="View" data-testid="view-request">👁</RouterLink></td>
          </tr>
          <tr v-if="rows.length === 0"><td colspan="6" class="text-slate-500">No onboarding requests match the filters.</td></tr>
        </tbody>
      </table>
      <div class="flex items-center gap-2 text-sm">
        <button class="btn" :disabled="page === 0" @click="page--; load()">Previous</button>
        <span>Page {{ page + 1 }} of {{ Math.max(pages, 1) }}</span>
        <button class="btn" :disabled="page + 1 >= pages" @click="page++; load()">Next</button>
      </div>
    </template>
  </section>
</template>
