<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api, errorText } from '../api'
import { fmtDate } from '../labels'
import type { OnboardingRequest, Page } from '../types'
import StatusLabel from '../components/StatusLabel.vue'
import ErrorBox from '../components/ErrorBox.vue'
import { hasRole } from '../auth'

const rows = ref<OnboardingRequest[]>([])
const error = ref('')
async function load() {
  if (!hasRole('APPLICANT')) return // a user without a role has no request yet (D14)
  try {
    rows.value = (await api<Page<OnboardingRequest>>('GET', '/v1/onboardingRequests?page=0&size=100')).content
  } catch (e) {
    error.value = errorText(e)
  }
}
onMounted(load)
</script>
<template>
  <div>
    <div class="mb-4 flex items-center">
      <h1 class="text-xl font-semibold">My onboarding requests</h1>
      <RouterLink
        to="/onboarding/application/onboarding-requests/new"
        class="btn-primary ml-auto"
        data-testid="create-request"
        >New onboarding request</RouterLink
      >
    </div>
    <ErrorBox :message="error" />
    <p v-if="!rows.length" class="text-sm text-slate-600" data-testid="no-requests">
      You have no onboarding requests.
    </p>
    <table v-else class="tbl card" data-testid="request-table">
      <thead>
        <tr>
          <th>Organisation name</th>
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
              :to="`/onboarding/application/onboarding-requests/${r.id}`"
              >{{ r.organization }}</RouterLink
            >
          </td>
          <td>{{ r.participantType?.label }}</td>
          <td><StatusLabel :value="r.status?.value" /></td>
          <td>{{ fmtDate(r.creationTimestamp) }}</td>
          <td>{{ fmtDate(r.lastStatusUpdateTimestamp) }}</td>
        </tr>
      </tbody>
    </table>
  </div>
</template>
