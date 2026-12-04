<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { api, errorText, type OnboardingRequest, type Page } from '../api'
import { STATUS, PARTICIPANT, fmt } from '../labels'
import StatusLabel from '../components/StatusLabel.vue'

// SIMPL-273 to 277, SIMPL-24268, D34: every request, filters (AND), date sorting kept across pages.
const router = useRouter()
const rows = ref<OnboardingRequest[]>([])
const pages = ref(0)
const page = ref(0)
const size = ref(10)
const status = ref('')
const email = ref('')
const organization = ref('')
const sort = ref('creationTimestamp,DESC')
const error = ref('')
const loaded = ref(false)

async function load() {
  error.value = ''
  const q = new URLSearchParams({ page: String(page.value), size: String(size.value), sort: sort.value })
  if (status.value) q.set('status', status.value)
  if (email.value.trim()) q.set('email', email.value.trim())
  if (organization.value.trim()) q.set('organization', organization.value.trim())
  try {
    const p = await api.get<Page<OnboardingRequest>>(`/v1/onboardingRequests?${q}`)
    rows.value = p.content
    pages.value = p.page.totalPages
  } catch (e) {
    error.value = errorText(e)
  }
  loaded.value = true
}
watch([status, email, organization, sort, size], () => { page.value = 0; load() })
onMounted(load)
const open = (r: OnboardingRequest) => router.push(`/onboarding/administration/${r.id}`)
</script>

<template>
  <section class="space-y-4">
    <h1 class="text-xl font-semibold">Onboarding requests</h1>
    <div class="card grid grid-cols-1 gap-3 md:grid-cols-4" data-testid="filters">
      <label><span class="label">Status</span>
        <select v-model="status" class="field" data-testid="filter-status">
          <option value="">All</option>
          <option v-for="(l, v) in STATUS" :key="v" :value="v">{{ l }}</option>
        </select></label>
      <label><span class="label">Applicant email</span><input v-model.lazy="email" class="field" data-testid="filter-email" /></label>
      <label><span class="label">Organisation name</span><input v-model.lazy="organization" class="field" data-testid="filter-organization" /></label>
      <label><span class="label">Sort by</span>
        <select v-model="sort" class="field" data-testid="sort">
          <option value="creationTimestamp,DESC">Request Date (newest first)</option>
          <option value="creationTimestamp,ASC">Request Date (oldest first)</option>
          <option value="lastStatusUpdateTimestamp,DESC">Last update date (newest first)</option>
          <option value="lastStatusUpdateTimestamp,ASC">Last update date (oldest first)</option>
        </select></label>
    </div>
    <p v-if="error" class="error">{{ error }}</p>
    <table v-if="loaded" class="tbl card" data-testid="request-table">
      <thead><tr><th>Status</th><th>Applicant email</th><th>Organisation name</th><th>Participant Type</th><th>Request Date</th><th>Last update date</th></tr></thead>
      <tbody>
        <tr v-for="r in rows" :key="r.id" class="cursor-pointer hover:bg-slate-50" tabindex="0" data-testid="request-row" @click="open(r)" @keydown.enter="open(r)">
          <td><StatusLabel :status="r.status.value!" /></td>
          <td>{{ r.applicant.email }}</td>
          <td>{{ r.organization }}</td>
          <td>{{ PARTICIPANT[r.participantType.value!] }}</td>
          <td>{{ fmt(r.creationTimestamp) }}</td>
          <td>{{ fmt(r.lastStatusUpdateTimestamp) }}</td>
        </tr>
        <tr v-if="rows.length === 0"><td colspan="6" class="text-slate-500" data-testid="empty-state">No onboarding requests are available.</td></tr>
      </tbody>
    </table>
    <div class="flex items-center gap-2 text-sm">
      <button class="btn" :disabled="page === 0" data-testid="prev-page" @click="page--; load()">Previous</button>
      <span>Page {{ page + 1 }} of {{ Math.max(pages, 1) }}</span>
      <button class="btn" :disabled="page + 1 >= pages" data-testid="next-page" @click="page++; load()">Next</button>
      <select v-model.number="size" class="field w-24" data-testid="page-size"><option :value="10">10</option><option :value="25">25</option><option :value="50">50</option><option :value="100">100</option></select>
    </div>
  </section>
</template>
