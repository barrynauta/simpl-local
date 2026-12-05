<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { api, ApiError, errorText, qs } from '../lib/api';
import { hasNoRole } from '../lib/auth';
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
const organization = ref('');
const applied = ref({ status: '', organization: '' });
const sortField = ref('creationTimestamp');
const sortDir = ref<'ASC' | 'DESC'>('DESC');
const loading = ref(true);
const error = ref('');

const filtered = computed(() => applied.value.status !== '' || applied.value.organization !== '');

async function load(): Promise<void> {
  loading.value = true;
  error.value = '';
  if (hasNoRole()) {
    rows.value = [];
    totalElements.value = 0;
    totalPages.value = 0;
    loading.value = false;
    return;
  }
  try {
    const res = await api<PageOf<OnboardingRequest>>(
      'GET',
      '/v1/onboardingRequests' +
        qs({
          page: page.value,
          size: 10,
          sort: `${sortField.value},${sortDir.value}`,
          status: applied.value.status,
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
  applied.value = { status: status.value, organization: organization.value.trim() };
  page.value = 0;
  void load();
}
function reset(): void {
  status.value = '';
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
const create = () => router.push('/onboarding/application/create-onboarding-request');

onMounted(load);
</script>

<template>
  <section>
    <h1 class="text-2xl font-semibold mb-4">My onboarding requests</h1>
    <p v-if="error" role="alert" class="field-error mb-3">{{ error }}</p>
    <p v-if="loading && rows.length === 0" class="text-slate-500" data-testid="loading">Loading...</p>
    <div v-else-if="!filtered && totalElements === 0 && !error" class="card" data-testid="empty-list">
      <p class="mb-4">
        There are no onboarding requests currently available for this profile. To start a request click the
        button below and fill in the required info.
      </p>
      <button type="button" class="btn-primary" data-testid="create-request" @click="create">
        Create onboarding request
      </button>
    </div>
    <template v-else>
      <div class="flex flex-wrap items-end gap-3 mb-4">
        <button type="button" class="btn-primary" data-testid="create-request" @click="create">
          Create onboarding request
        </button>
        <form
          class="flex flex-wrap items-end gap-3 ml-auto"
          aria-label="Filters"
          data-testid="filters"
          @submit.prevent="apply"
        >
          <div>
            <label for="filter-status" class="label">Request Status</label>
            <select id="filter-status" v-model="status" class="input" data-testid="filter-status">
              <option value="">All</option>
              <option v-for="s in STATUSES" :key="s" :value="s">{{ statusLabel(s) }}</option>
            </select>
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
          <button type="submit" class="btn-secondary" data-testid="filter-apply">Apply</button>
          <button type="button" class="btn-secondary" data-testid="filter-reset" @click="reset">Reset</button>
        </form>
      </div>
      <table class="table bg-white" data-testid="request-table">
        <thead>
          <tr>
            <th scope="col">Request Status</th>
            <th scope="col" :aria-sort="ariaSort('organization')">
              <button type="button" data-testid="sort-organization" @click="sortBy('organization')">
                Organisation Name
              </button>
            </th>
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
            <th scope="col">Actions</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="rows.length === 0">
            <td colspan="6" data-testid="no-match">No onboarding requests match the filters.</td>
          </tr>
          <tr v-for="r in rows" :key="r.id" data-testid="request-row" :data-request-id="r.id">
            <td><StatusCell :status="r.status?.value" :requested="additionalDocumentsRequested(r)" /></td>
            <td data-testid="cell-organization">{{ r.organization }}</td>
            <td data-testid="cell-participant-type">{{ participantTypeLabel(r.participantType?.value) }}</td>
            <td data-testid="cell-request-date">{{ formatDate(r.creationTimestamp) }}</td>
            <td data-testid="cell-last-update">{{ formatDate(r.lastStatusUpdateTimestamp) }}</td>
            <td>
              <RouterLink
                :to="'/onboarding/application/onboarding-requests/' + r.id"
                class="btn-secondary"
                :aria-label="'View'"
                title="View"
                data-testid="view-request"
              >
                <svg
                  aria-hidden="true"
                  width="16"
                  height="16"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="2"
                >
                  <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z" />
                  <circle cx="12" cy="12" r="3" />
                </svg>
              </RouterLink>
            </td>
          </tr>
        </tbody>
      </table>
      <PagerBar :page="page" :total-pages="totalPages" :total-elements="totalElements" @go="go" />
    </template>
  </section>
</template>
