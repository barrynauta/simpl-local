<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import DataTable from 'primevue/datatable'
import Column from 'primevue/column'
import { SButton, SLoadingSpinner } from '@simpl/vue-components'
import {
  RESOURCE_TYPES,
  SCHEMA_TYPES,
  STATUSES,
  revokeSchema,
  type SchemaItem,
  type SchemaType,
} from '@/api/schemas'
import { useSchemaListStore } from '@/stores/schemas'
import { useSessionStore } from '@/stores/session'
import { useNotificationStore } from '@/stores/notifications'
import { useProblem } from '@/composables/useProblem'
import { useDownload } from '@/composables/useDownload'
import RevokeDialog from '@/components/RevokeDialog.vue'
import PagingControls from '@/components/PagingControls.vue'

const { t } = useI18n()
const router = useRouter()
const route = useRoute()
const list = useSchemaListStore()
const session = useSessionStore()
const notifications = useNotificationStore()
const describe = useProblem()
const download = useDownload()

const revokeTarget = ref<SchemaItem | null>(null)
const revokeOpen = ref(false)
const revoking = ref(false)

const loadError = computed(() => (list.error ? describe(list.error, 'list') : null))
const showTable = computed(() => !loadError.value)

function reload(): Promise<void> {
  return list.load()
}

function onSchemaType(event: Event): void {
  list.setSchemaType((event.target as HTMLSelectElement).value as SchemaType)
  void reload()
}

function onFilterChange(): void {
  list.filter.page = 1
  void reload()
}

function onPage(page: number): void {
  list.filter.page = page
  void reload()
}

function onPageSize(size: number | string): void {
  list.filter.pageSize = Number(size)
  list.filter.page = 1
  void reload()
}

function askRevoke(item: SchemaItem): void {
  revokeTarget.value = item
  revokeOpen.value = true
}

async function confirmRevoke(): Promise<void> {
  const target = revokeTarget.value
  if (!target) return
  revoking.value = true
  try {
    await revokeSchema(target.name, target.schemaType)
    revokeOpen.value = false
    notifications.success(t('revoke.successTitle'), t('revoke.successText'))
    await reload()
  } catch (error) {
    revokeOpen.value = false
    const message = describe(error, 'revoke')
    if (message.kind !== 'unauthorized') {
      notifications.error(message.title, message.lines.join(' '))
    }
  } finally {
    revoking.value = false
  }
}

function formatDate(value?: string | null): string {
  return value ? new Date(value).toLocaleString() : ''
}

function openSchema(item: SchemaItem): void {
  void router.push({ name: 'schema', params: { name: item.name }, query: { schemaType: item.schemaType } })
}

onMounted(() => {
  const created = route.query.created
  if (typeof created === 'string' && created) {
    notifications.success(t('create.successTitle'), t('create.successText', { name: created }))
    void router.replace({ name: 'schemas' })
  }
  void reload()
})

defineExpose({ confirmRevoke, askRevoke, onPage, onPageSize, onFilterChange, onSchemaType })
</script>

<template>
  <section class="flex flex-col gap-4">
    <div class="flex items-center justify-between">
      <h1 class="text-2xl font-semibold">{{ t('list.heading') }}</h1>
      <SButton
        data-testid="create-schema"
        :disabled="!session.isAdmin"
        :title="session.isAdmin ? '' : t('list.noWriteRole')"
        @click="router.push({ name: 'create-schema' })"
      >
        {{ t('list.create') }}
      </SButton>
    </div>
    <p v-if="!session.isAdmin" class="text-sm" data-testid="no-write-role">{{ t('list.noWriteRole') }}</p>

    <div
      v-if="loadError"
      role="alert"
      class="rounded border border-red-300 bg-red-50 p-4"
      data-testid="list-error"
    >
      {{ loadError.title }}
    </div>

    <template v-if="showTable">
      <form class="flex flex-wrap gap-4" data-testid="filters" @submit.prevent>
        <label class="flex flex-col text-sm">
          {{ t('list.filterSchemaType') }}
          <select
            data-testid="filter-schema-type"
            class="rounded border p-2"
            :value="list.filter.schemaType"
            @change="onSchemaType"
          >
            <option v-for="type in SCHEMA_TYPES" :key="type" :value="type">
              {{ t(`schemaType.${type}`) }}
            </option>
          </select>
        </label>
        <label class="flex flex-col text-sm">
          {{ t('list.filterResourceType') }}
          <select
            v-model="list.filter.resourceType"
            data-testid="filter-resource-type"
            class="rounded border p-2"
            :disabled="list.filter.schemaType === 'SEARCH'"
            @change="onFilterChange"
          >
            <option value="">{{ t('resourceType.all') }}</option>
            <option v-for="type in RESOURCE_TYPES" :key="type" :value="type">
              {{ t(`resourceType.${type}`) }}
            </option>
          </select>
        </label>
        <label class="flex flex-col text-sm">
          {{ t('list.filterStatus') }}
          <select
            v-model="list.filter.status"
            data-testid="filter-status"
            class="rounded border p-2"
            @change="onFilterChange"
          >
            <option value="">{{ t('status.all') }}</option>
            <option v-for="status in STATUSES" :key="status" :value="status">
              {{ t(`status.${status}`) }}
            </option>
          </select>
        </label>
      </form>

      <SLoadingSpinner v-if="list.loading" id="list-loading" />
      <DataTable :value="list.items" data-key="name" removable-sort data-testid="schema-table">
        <template #empty>
          <span data-testid="list-empty">{{ t('list.empty') }}</span>
        </template>
        <Column field="name" :header="t('list.colName')" sortable>
          <template #body="{ data }">
            <RouterLink
              :to="{ name: 'schema', params: { name: data.name }, query: { schemaType: data.schemaType } }"
              class="text-[var(--color-primary)] underline"
              :data-testid="`name-${data.name}`"
              >{{ data.name }}</RouterLink
            >
          </template>
        </Column>
        <Column field="title" :header="t('list.colTitle')" sortable />
        <Column field="description" :header="t('list.colDescription')" />
        <Column field="resourceType" :header="t('list.colResourceType')" />
        <Column field="schemaType" :header="t('list.colSchemaType')" />
        <Column field="version" :header="t('list.colVersion')" sortable />
        <Column field="changelog" :header="t('list.colChangelog')" />
        <Column field="status" :header="t('list.colStatus')" sortable />
        <Column field="created" :header="t('list.colCreated')" sortable>
          <template #body="{ data }">{{ formatDate(data.created) }}</template>
        </Column>
        <Column :header="t('list.colActions')">
          <template #body="{ data }">
            <div class="flex gap-2">
              <SButton
                :data-testid="`view-${data.name}`"
                variant="flat"
                size="small"
                @click="openSchema(data)"
              >
                {{ t('list.view') }}
              </SButton>
              <SButton
                :data-testid="`download-${data.name}`"
                variant="flat"
                size="small"
                @click="download(data.name, data.schemaType)"
              >
                {{ t('list.download') }}
              </SButton>
              <SButton
                v-if="data.status === 'PUBLISHED'"
                :data-testid="`revoke-${data.name}`"
                severity="danger"
                variant="outline"
                size="small"
                :disabled="!session.isAdmin"
                @click="askRevoke(data)"
              >
                {{ t('list.revoke') }}
              </SButton>
            </div>
          </template>
        </Column>
      </DataTable>
      <PagingControls
        id="schema-paginator"
        :total-records="list.total"
        :rows-per-page="list.filter.pageSize"
        :rows-per-page-options="[10, 20, 50]"
        :current-page="list.filter.page"
        @update:current-page="onPage"
        @update:rows-per-page="onPageSize"
      />
    </template>

    <RevokeDialog
      v-if="revokeTarget"
      v-model="revokeOpen"
      :name="revokeTarget.name"
      :busy="revoking"
      @confirm="confirmRevoke"
    />
  </section>
</template>
