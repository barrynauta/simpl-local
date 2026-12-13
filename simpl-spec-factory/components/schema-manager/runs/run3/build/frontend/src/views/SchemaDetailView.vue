<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import DataTable from 'primevue/datatable'
import Column from 'primevue/column'
import { SButton, SLoadingSpinner } from '@simpl/vue-components'
import { listSchemas, listVersions, type SchemaItem, type SchemaType, type VersionItem } from '@/api/schemas'
import PagingControls from '@/components/PagingControls.vue'
import { useSchemaListStore } from '@/stores/schemas'
import { useSessionStore } from '@/stores/session'
import { useNotificationStore } from '@/stores/notifications'
import { useProblem } from '@/composables/useProblem'
import { useDownload } from '@/composables/useDownload'
import type { UiMessage } from '@/api/problems'

const props = defineProps<{ name: string }>()
const { t } = useI18n()
const route = useRoute()
const router = useRouter()
const list = useSchemaListStore()
const session = useSessionStore()
const notifications = useNotificationStore()
const describe = useProblem()
const download = useDownload()

const schemaType = computed<SchemaType>(() => (route.query.schemaType === 'SEARCH' ? 'SEARCH' : 'RESOURCE'))
const looked = ref<SchemaItem | null>(null)
const schema = computed(() => list.find(props.name, schemaType.value) ?? looked.value ?? undefined)

/** Opened by a direct link: find the schema in the list (sorted by name, D31) for its title and resource type. */
async function lookupSchema(): Promise<void> {
  if (list.find(props.name, schemaType.value)) return
  try {
    for (let next = 1; next <= 50; next++) {
      const result = await listSchemas({ schemaType: schemaType.value, page: next, pageSize: 1000 })
      const hit = result.metadata.find((item) => item.name === props.name)
      if (hit) {
        looked.value = hit
        return
      }
      if (!result.next || result.metadata.length === 0) return
    }
  } catch {
    // The summary is optional; the versions table reports its own errors.
  }
}
const versions = ref<VersionItem[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(20)
const loading = ref(false)
const error = ref<UiMessage | null>(null)

async function load(): Promise<void> {
  loading.value = true
  error.value = null
  try {
    const result = await listVersions(props.name, schemaType.value, page.value, pageSize.value)
    versions.value = result.metadata
    total.value = result.total
  } catch (e) {
    versions.value = []
    error.value = describe(e, 'versions')
  } finally {
    loading.value = false
  }
}

function onPage(next: number): void {
  page.value = next
  void load()
}

function onPageSize(size: number | string): void {
  pageSize.value = Number(size)
  page.value = 1
  void load()
}

function formatDate(value?: string | null): string {
  return value ? new Date(value).toLocaleString() : ''
}

onMounted(() => {
  const created = route.query.versionCreated
  if (typeof created === 'string' && created) {
    notifications.success(
      t('detail.versionCreatedTitle'),
      t('detail.versionCreatedText', { name: props.name, version: created }),
    )
    void router.replace({
      name: 'schema',
      params: { name: props.name },
      query: { schemaType: schemaType.value },
    })
  }
  void load()
  void lookupSchema()
})

defineExpose({ onPage, onPageSize, load })
</script>

<template>
  <section class="flex flex-col gap-4">
    <RouterLink to="/" class="text-sm underline" data-testid="back">{{ t('detail.back') }}</RouterLink>
    <div class="flex items-center justify-between">
      <div>
        <h1 class="text-2xl font-semibold" data-testid="schema-name">{{ name }}</h1>
        <p class="text-sm" data-testid="schema-type">{{ t(`schemaType.${schemaType}`) }}</p>
        <p v-if="schema" class="text-sm" data-testid="schema-summary">
          {{ schema.title }} <span v-if="schema.resourceType">| {{ schema.resourceType }}</span> |
          {{ schema.status }}
        </p>
      </div>
      <div class="flex gap-2">
        <SButton data-testid="download-latest" variant="outline" @click="download(name, schemaType)">
          {{ t('detail.downloadLatest') }}
        </SButton>
        <SButton
          data-testid="new-version"
          :disabled="!session.isAdmin"
          @click="router.push({ name: 'new-version', params: { name }, query: { schemaType } })"
        >
          {{ t('detail.newVersion') }}
        </SButton>
      </div>
    </div>

    <div
      v-if="error"
      role="alert"
      class="rounded border border-red-300 bg-red-50 p-4"
      data-testid="versions-error"
    >
      <p>{{ error.title }}</p>
      <p v-for="(line, index) in error.lines" :key="index" class="text-sm">{{ line }}</p>
    </div>

    <template v-else>
      <h2 class="text-xl font-semibold">{{ t('detail.versions') }}</h2>
      <SLoadingSpinner v-if="loading" id="versions-loading" />
      <DataTable :value="versions" data-key="version" removable-sort data-testid="version-table">
        <template #empty>
          <span data-testid="versions-empty">{{ t('detail.empty') }}</span>
        </template>
        <Column field="version" :header="t('detail.colVersion')" sortable />
        <Column field="schemaType" :header="t('detail.colSchemaType')" />
        <Column :header="t('detail.colResourceType')">
          <template #body>{{ schema?.resourceType ?? '' }}</template>
        </Column>
        <Column field="created" :header="t('detail.colCreated')" sortable>
          <template #body="{ data }">{{ formatDate(data.created) }}</template>
        </Column>
        <Column field="changelog" :header="t('detail.colChangelog')" />
        <Column :header="t('detail.colActions')">
          <template #body="{ data }">
            <SButton
              :data-testid="`download-version-${data.version}`"
              variant="flat"
              size="small"
              @click="download(name, schemaType, data.version)"
            >
              {{ t('detail.download') }}
            </SButton>
          </template>
        </Column>
      </DataTable>
      <PagingControls
        id="version-paginator"
        :total-records="total"
        :rows-per-page="pageSize"
        :rows-per-page-options="[10, 20, 50]"
        :current-page="page"
        @update:current-page="onPage"
        @update:rows-per-page="onPageSize"
      />
    </template>
  </section>
</template>
