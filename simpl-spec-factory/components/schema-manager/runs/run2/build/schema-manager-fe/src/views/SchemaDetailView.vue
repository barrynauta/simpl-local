<script setup lang="ts">
import Button from 'primevue/button';
import Message from 'primevue/message';
import { computed, onMounted, ref } from 'vue';
import { useI18n } from 'vue-i18n';
import { useRoute, useRouter } from 'vue-router';
import { canWrite } from '../auth';
import { errorMessage, type UiMessage } from '../api/messages';
import { listVersions, type Page, type SchemaType, type VersionItem } from '../api/schemas';
import { downloadSchema } from '../utils/downloadSchema';
import { formatDate, sortRows, toggleSort, type SortState } from '../utils/sort';

type Column = 'version' | 'schemaType' | 'created' | 'changelog';

const PAGE_SIZE = 20;
const props = defineProps<{ name: string }>();
const { t } = useI18n();
const route = useRoute();
const router = useRouter();

const schemaType = computed<SchemaType>(() => (route.query.schemaType === 'SEARCH' ? 'SEARCH' : 'RESOURCE'));
const page = ref(1);
const result = ref<Page<VersionItem> | null>(null);
const failure = ref<UiMessage | null>(null);
const sort = ref<SortState<Column>>({ key: null, direction: 'asc' });
const columns: Column[] = ['version', 'schemaType', 'created', 'changelog'];
const rows = computed(() => sortRows(result.value?.metadata ?? [], sort.value));
const writer = computed(() => canWrite());

async function load(): Promise<void> {
  failure.value = null;
  try {
    result.value = await listVersions(props.name, schemaType.value, page.value, PAGE_SIZE);
  } catch (error) {
    result.value = null;
    failure.value = errorMessage(error);
  }
}

function goTo(target: number): void {
  page.value = target;
  void load();
}

function cell(item: VersionItem, column: Column): string {
  return column === 'created' ? formatDate(item.created) : String(item[column] ?? '');
}

onMounted(load);
</script>

<template>
  <section>
    <div class="mb-4 flex flex-wrap items-center justify-between gap-2">
      <h1 class="text-2xl font-semibold" data-testid="detail-heading">{{ t('detail.heading', { name }) }}</h1>
      <div class="flex gap-2">
        <Button
          severity="secondary"
          data-testid="back"
          :label="t('detail.back')"
          @click="router.push({ name: 'list' })"
        />
        <Button
          severity="secondary"
          data-testid="download-latest"
          :label="t('detail.downloadLatest')"
          @click="downloadSchema(name, schemaType)"
        />
        <Button
          v-if="writer"
          data-testid="new-version"
          :label="t('detail.newVersion')"
          @click="router.push({ name: 'newVersion', params: { name }, query: { schemaType } })"
        />
      </div>
    </div>
    <div v-if="failure" data-testid="versions-error">
      <Message severity="error">
        <strong>{{ t('detail.loadError') }}</strong>
        <div>{{ failure.summary }}: {{ failure.lines.join(' ') }}</div>
      </Message>
    </div>
    <template v-else-if="result">
      <table class="w-full border-collapse bg-white text-sm shadow" data-testid="version-table">
        <thead>
          <tr class="bg-gray-100 text-left">
            <th v-for="column in columns" :key="column" class="border-b px-3 py-2">
              <button
                type="button"
                class="font-semibold"
                :data-testid="`sort-${column}`"
                @click="sort = toggleSort(sort, column)"
              >
                {{ t(`detail.columns.${column}`) }}
              </button>
            </th>
            <th class="border-b px-3 py-2">{{ t('detail.columns.actions') }}</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in rows" :key="item.version" data-testid="version-row">
            <td v-for="column in columns" :key="column" class="border-b px-3 py-2">
              {{ cell(item, column) }}
            </td>
            <td class="border-b px-3 py-2">
              <Button
                size="small"
                severity="secondary"
                data-testid="download-version"
                :label="t('list.download')"
                @click="downloadSchema(name, schemaType, item.version)"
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
  </section>
</template>
