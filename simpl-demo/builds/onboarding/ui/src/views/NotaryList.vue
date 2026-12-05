<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { api, ApiError, errorText, qs } from '../lib/api';
import {
  additionalDocumentsRequested,
  formatDate,
  participantTypeLabel,
  STATUSES,
  statusLabel,
} from '../lib/labels';
import { deny } from '../lib/ui';
import StatusCell from '../components/StatusCell.vue';
import PagerBar from '../components/PagerBar.vue';
import type { OnboardingRequest, PageOf } from '../lib/types';

const router = useRouter();
const rows = ref<OnboardingRequest[]>([]);
const page = ref(0);
const totalPages = ref(0);
const totalElements = ref(0);
const status = ref('');
const email = ref('');
const organization = ref('');
const applied = ref({ status: '', email: '', organization: '' });
const sortField = ref('creationTimestamp');
const sortDir = ref<'ASC' | 'DESC'>('DESC');
const loading = ref(true);
const error = ref('');

async function load(): Promise<void> {
  loading.value = true;
  error.value = '';
  try {
    const res = await api<PageOf<OnboardingRequest>>(
      'GET',
      '/v1/onboardingRequests' +
        qs({
          page: page.value,
          size: 10,
          sort: `${sortField.value},${sortDir.value}`,
          status: applied.value.status,
          email: applied.value.email,
          organization: applied.value.organization,
        }),
    );
    rows.value = res.content;
    totalPages.value = res.page.totalPages;
    totalElements.value = res.page.totalElements;
  } catch (e) {
    if (e instanceof ApiError && e.status === 403) deny(router.currentRoute.value.fullPath);
    else error.value = errorText(e);
  } finally {
    loading.value = false;
  }
}

function apply(): void {
  applied.value = {
    status: status.value,
    email: email.value.trim(),
    organization: organization.value.trim(),
  };
  page.value = 0;
  void load();
}
function reset(): void {
  status.value = '';
  email.value = '';
  organization.value = '';
  apply();
}
function sortBy(field: string): void {
  if (sortField.value === field) sortDir.value = sortDir.value === 'ASC' ? 'DESC' : 'ASC';
  else {
    sortField.value = field;
    sortDir.value = 'ASC';
  }
  void load();
}
function ariaSort(field: string): 'ascending' | 'descending' | 'none' {
  if (sortField.value !== field) return 'none';
  return sortDir.value === 'ASC' ? 'ascending' : 'descending';
}
function go(p: number): void {
  page.value = p;
  void load();
}
const open = (id: string) => router.push('/onboarding/administration/' + id);

onMounted(load);
</script>

<template>
  <section>
    <h1 class="text-2xl font-semibold mb-4">Onboarding requests</h1>
    <form
      class="card flex flex-wrap items-end gap-3 mb-4"
      aria-label="Filters"
      data-testid="filters"
      @submit.prevent="apply"
    >
      <div>
        <label for="filter-status" class="label">Status</label>
        <select id="filter-status" v-model="status" class="input" data-testid="filter-status">
          <option value="">All</option>
          <option v-for="s in STATUSES" :key="s" :value="s">{{ statusLabel(s) }}</option>
        </select>
      </div>
      <div>
        <label for="filter-email" class="label">Applicant email</label>
        <input id="filter-email" v-model="email" class="input" type="text" data-testid="filter-email" />
      </div>
      <div>
        <label for="filter-organization" class="label">Organisation name</label>
        <input
          id="filter-organization"
          v-model="organization"
          class="input"
          type="text"
          data-testid="filter-organization"
        />
      </div>
      <button type="submit" class="btn-primary" data-testid="filter-apply">Apply</button>
      <button type="button" class="btn-secondary" data-testid="filter-reset" @click="reset">Reset</button>
    </form>
    <p v-if="error" role="alert" class="field-error mb-3">{{ error }}</p>
    <table class="table bg-white" data-testid="request-table" :aria-busy="loading">
      <thead>
        <tr>
          <th scope="col">Status</th>
          <th scope="col">Organisation name</th>
          <th scope="col">Applicant email</th>
          <th scope="col">Participant Type</th>
          <th scope="col" :aria-sort="ariaSort('creationTimestamp')">
            <button type="button" data-testid="sort-creationTimestamp" @click="sortBy('creationTimestamp')">
              Request Date
            </button>
          </th>
          <th scope="col" :aria-sort="ariaSort('lastStatusUpdateTimestamp')">
            <button
              type="button"
              data-testid="sort-lastStatusUpdateTimestamp"
              @click="sortBy('lastStatusUpdateTimestamp')"
            >
              Last update date
            </button>
          </th>
        </tr>
      </thead>
      <tbody>
        <tr v-if="!loading && rows.length === 0">
          <td colspan="6" data-testid="empty-table">No onboarding requests available</td>
        </tr>
        <tr
          v-for="r in rows"
          :key="r.id"
          class="cursor-pointer hover:bg-blue-50"
          data-testid="request-row"
          :data-request-id="r.id"
          @click="open(r.id)"
        >
          <td><StatusCell :status="r.status?.value" :requested="additionalDocumentsRequested(r)" /></td>
          <td data-testid="cell-organization">
            <RouterLink
              :to="'/onboarding/administration/' + r.id"
              class="text-blue-800 underline"
              @click.stop
              >{{ r.organization }}</RouterLink
            >
          </td>
          <td data-testid="cell-applicant-email">{{ r.applicant?.email }}</td>
          <td data-testid="cell-participant-type">{{ participantTypeLabel(r.participantType?.value) }}</td>
          <td data-testid="cell-request-date">{{ formatDate(r.creationTimestamp) }}</td>
          <td data-testid="cell-last-update">{{ formatDate(r.lastStatusUpdateTimestamp) }}</td>
        </tr>
      </tbody>
    </table>
    <PagerBar :page="page" :total-pages="totalPages" :total-elements="totalElements" @go="go" />
  </section>
</template>
