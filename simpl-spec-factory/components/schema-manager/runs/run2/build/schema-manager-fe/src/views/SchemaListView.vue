<script setup lang="ts">
import Button from 'primevue/button';
import Dialog from 'primevue/dialog';
import Message from 'primevue/message';
import { computed, onMounted, reactive, ref, watch } from 'vue';
import { useI18n } from 'vue-i18n';
import { useRouter } from 'vue-router';
import { canWrite } from '../auth';
import { errorMessage } from '../api/messages';
import {
  listSchemas,
  revokeSchema,
  RESOURCE_TYPES,
  type Page,
  type SchemaItem,
  type SchemaStatus,
  type SchemaType,
} from '../api/schemas';
import { useNotifications } from '../stores/notifications';
import { downloadSchema } from '../utils/downloadSchema';
import { formatDate, sortRows, toggleSort, type SortState } from '../utils/sort';

type Column =
  | 'name'
  | 'title'
  | 'description'
  | 'schemaType'
  | 'resourceType'
  | 'version'
  | 'status'
  | 'created';

const PAGE_SIZE = 20;
const { t } = useI18n();
const router = useRouter();
const notifications = useNotifications();

const filter = reactive<{ schemaType: SchemaType; status: '' | SchemaStatus; resourceType: string }>({
  schemaType: 'RESOURCE',
  status: '',
  resourceType: '',
});
const page = ref(1);
const result = ref<Page<SchemaItem> | null>(null);
const loading = ref(false);
const loadFailed = ref(false);
const sort = ref<SortState<Column>>({ key: null, direction: 'asc' });
const revokeTarget = ref<SchemaItem | null>(null);
const revoking = ref(false);
const writer = computed(() => canWrite());

const columns: Column[] = [
  'name',
  'title',
  'description',
  'schemaType',
  'resourceType',
  'version',
  'status',
  'created',
];
const rows = computed(() => sortRows(result.value?.metadata ?? [], sort.value));
const resourceTypeDisabled = computed(() => filter.schemaType === 'SEARCH');

// D34: SEARCH clears and disables the resource type filter.
watch(
  () => filter.schemaType,
  (type) => {
    if (type === 'SEARCH') {
      filter.resourceType = '';
    }
  },
);

async function load(): Promise<void> {
  loading.value = true;
  loadFailed.value = false;
  try {
    result.value = await listSchemas({
      schemaType: filter.schemaType,
      status: filter.status || undefined,
      resourceType: filter.resourceType || undefined,
      page: page.value,
      pageSize: PAGE_SIZE,
    });
  } catch {
    result.value = null;
    loadFailed.value = true;
  } finally {
    loading.value = false;
  }
}

function applyFilters(): void {
  page.value = 1;
  void load();
}

function goTo(target: number): void {
  page.value = target;
  void load();
}

function sortBy(column: Column): void {
  sort.value = toggleSort(sort.value, column);
}

function sortMark(column: Column): string {
  if (sort.value.key !== column) {
    return '';
  }
  return sort.value.direction === 'asc' ? ' ▲' : ' ▼';
}

function openDetail(item: SchemaItem): void {
  void router.push({ name: 'detail', params: { name: item.name }, query: { schemaType: item.schemaType } });
}

function askRevoke(item: SchemaItem): void {
  revokeTarget.value = item;
}

function cancelRevoke(): void {
  revokeTarget.value = null;
}

async function confirmRevoke(): Promise<void> {
  const target = revokeTarget.value;
  if (!target) {
    return;
  }
  revoking.value = true;
  try {
    await revokeSchema(target.name, target.schemaType);
    notifications.push('success', t('revoke.successSummary'), t('revoke.successDetail'));
    revokeTarget.value = null;
    await load();
  } catch (error) {
    revokeTarget.value = null;
    const message = errorMessage(error);
    notifications.push('error', message.summary, message.lines.join(' '));
  } finally {
    revoking.value = false;
  }
}

function cell(item: SchemaItem, column: Column): string {
  if (column === 'created') {
    return formatDate(item.created);
  }
  return String(item[column] ?? '');
}

onMounted(load);
</script>

<template>
  <section>
    <div class="mb-4 flex items-center justify-between">
      <h1 class="text-2xl font-semibold">{{ t('list.heading') }}</h1>
      <Button
        v-if="writer"
        data-testid="new-schema"
        :label="t('list.newSchema')"
        icon="pi pi-plus"
        @click="router.push({ name: 'create' })"
      />
    </div>

    <form class="mb-4 flex flex-wrap items-end gap-4" data-testid="filters" @submit.prevent="applyFilters">
      <label class="flex flex-col text-sm">
        {{ t('list.schemaType') }}
        <select v-model="filter.schemaType" data-testid="filter-schemaType" class="rounded border px-2 py-1">
          <option value="RESOURCE">RESOURCE</option>
          <option value="SEARCH">SEARCH</option>
        </select>
      </label>
      <label class="flex flex-col text-sm">
        {{ t('list.status') }}
        <select v-model="filter.status" data-testid="filter-status" class="rounded border px-2 py-1">
          <option value="">{{ t('list.all') }}</option>
          <option value="PUBLISHED">PUBLISHED</option>
          <option value="REVOKED">REVOKED</option>
        </select>
      </label>
      <label class="flex flex-col text-sm">
        {{ t('list.resourceType') }}
        <select
          v-model="filter.resourceType"
          data-testid="filter-resourceType"
          class="rounded border px-2 py-1"
          :disabled="resourceTypeDisabled"
        >
          <option value="">{{ t('list.all') }}</option>
          <option v-for="type in RESOURCE_TYPES" :key="type" :value="type">{{ type }}</option>
        </select>
      </label>
      <Button type="submit" data-testid="apply-filters" :label="t('list.apply')" severity="secondary" />
    </form>

    <div v-if="loadFailed" data-testid="load-error">
      <Message severity="error">{{ t('list.loadError') }}</Message>
      <Button class="mt-2" data-testid="retry" :label="t('list.retry')" severity="secondary" @click="load" />
    </div>
    <p v-else-if="loading && !result" data-testid="loading">{{ t('list.loading') }}</p>
    <template v-else-if="result">
      <table class="w-full border-collapse bg-white text-sm shadow" data-testid="schema-table">
        <thead>
          <tr class="bg-gray-100 text-left">
            <th v-for="column in columns" :key="column" class="border-b px-3 py-2">
              <button
                type="button"
                class="font-semibold"
                :data-testid="`sort-${column}`"
                @click="sortBy(column)"
              >
                {{ t(`list.columns.${column}`) }}{{ sortMark(column) }}
              </button>
            </th>
            <th class="border-b px-3 py-2">{{ t('list.columns.actions') }}</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="rows.length === 0">
            <td :colspan="columns.length + 1" class="px-3 py-4 text-center" data-testid="empty">
              {{ t('list.empty') }}
            </td>
          </tr>
          <tr v-for="item in rows" :key="`${item.schemaType}:${item.name}`" data-testid="schema-row">
            <td v-for="column in columns" :key="column" class="border-b px-3 py-2">
              <a
                v-if="column === 'name'"
                href="#"
                class="text-blue-700 underline"
                data-testid="schema-name"
                @click.prevent="openDetail(item)"
                >{{ item.name }}</a
              >
              <template v-else>{{ cell(item, column) }}</template>
            </td>
            <td class="flex gap-2 border-b px-3 py-2">
              <Button
                size="small"
                severity="secondary"
                data-testid="download"
                :label="t('list.download')"
                @click="downloadSchema(item.name, item.schemaType)"
              />
              <Button
                v-if="writer && item.status === 'PUBLISHED'"
                size="small"
                severity="danger"
                data-testid="revoke"
                :label="t('list.revoke')"
                @click="askRevoke(item)"
              />
            </td>
          </tr>
        </tbody>
      </table>
      <div v-if="result.totalPages > 1" class="mt-3 flex items-center gap-3" data-testid="pager">
        <Button
          size="small"
          severity="secondary"
          data-testid="previous"
          :label="t('list.previous')"
          :disabled="page <= 1"
          @click="goTo(page - 1)"
        />
        <span>{{ t('list.pageOf', { page: result.page, total: result.totalPages }) }}</span>
        <Button
          size="small"
          severity="secondary"
          data-testid="next"
          :label="t('list.next')"
          :disabled="!result.next"
          @click="goTo(page + 1)"
        />
      </div>
    </template>

    <Dialog
      :visible="revokeTarget !== null"
      modal
      append-to="self"
      :header="t('revoke.header')"
      :closable="false"
      data-testid="revoke-dialog"
    >
      <p data-testid="revoke-question">{{ t('revoke.question', { name: revokeTarget?.name ?? '' }) }}</p>
      <template #footer>
        <Button
          severity="secondary"
          data-testid="revoke-cancel"
          :label="t('revoke.cancel')"
          @click="cancelRevoke"
        />
        <Button
          severity="danger"
          data-testid="revoke-confirm"
          :label="t('revoke.confirm')"
          :loading="revoking"
          @click="confirmRevoke"
        />
      </template>
    </Dialog>
  </section>
</template>
