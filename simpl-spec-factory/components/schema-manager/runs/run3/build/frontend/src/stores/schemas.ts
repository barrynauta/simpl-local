import { defineStore } from 'pinia'
import { ref } from 'vue'
import { listSchemas, type ListFilter, type SchemaItem } from '@/api/schemas'
import { ApiError } from '@/api/client'

/** The schema list with its filters and paging (D30, D31, D34). */
export const useSchemaListStore = defineStore('schemaList', () => {
  const filter = ref<ListFilter>({
    status: '',
    schemaType: 'RESOURCE',
    resourceType: '',
    page: 1,
    pageSize: 20,
  })
  const items = ref<SchemaItem[]>([])
  const total = ref(0)
  const loading = ref(false)
  const error = ref<ApiError | null>(null)

  async function load(): Promise<void> {
    loading.value = true
    error.value = null
    try {
      const page = await listSchemas(filter.value)
      items.value = page.metadata
      total.value = page.total
    } catch (e) {
      items.value = []
      total.value = 0
      error.value = e instanceof ApiError ? e : new ApiError(0, { detail: String(e) })
    } finally {
      loading.value = false
    }
  }

  /** SEARCH clears the resource type (D34); every filter change goes back to page 1. */
  function setSchemaType(schemaType: ListFilter['schemaType']): void {
    filter.value.schemaType = schemaType
    if (schemaType === 'SEARCH') filter.value.resourceType = ''
    filter.value.page = 1
  }

  function find(name: string, schemaType: string): SchemaItem | undefined {
    return items.value.find((item) => item.name === name && item.schemaType === schemaType)
  }

  return { filter, items, total, loading, error, load, setSchemaType, find }
})
