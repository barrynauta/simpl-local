<script setup lang="ts">
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { SPaginator } from '@simpl/vue-components'

/**
 * SPaginator of @simpl/vue-components with two additions:
 * - its four icon-only buttons get an accessible name (WCAG 4.1.2, axe rule button-name); the library offers no prop for it;
 * - it is hidden when there are no rows (SIMPL-32790: pagination controls hidden on an empty result).
 */
const props = defineProps<{
  id: string
  totalRecords: number
  rowsPerPage: number
  currentPage: number
  rowsPerPageOptions?: number[]
}>()
const emit = defineEmits<{
  (e: 'update:currentPage', page: number): void
  (e: 'update:rowsPerPage', rows: number): void
}>()

const { t } = useI18n()
const root = ref<HTMLElement | null>(null)
let observer: MutationObserver | null = null

const BUTTONS: Array<[string, string]> = [
  ['first-page', 'paging.first'],
  ['prev-page', 'paging.previous'],
  ['next-page', 'paging.next'],
  ['last-page', 'paging.last'],
]

function label(): void {
  const host = root.value
  if (!host) {
    return
  }
  for (const [suffix, key] of BUTTONS) {
    const button = host.querySelector<HTMLButtonElement>(`#${props.id}-${suffix}`)
    const text = t(key)
    if (button && button.getAttribute('aria-label') !== text) {
      button.setAttribute('aria-label', text)
      button.setAttribute('title', text)
    }
  }
}

function observe(): void {
  observer?.disconnect()
  observer = null
  if (root.value && typeof MutationObserver !== 'undefined') {
    observer = new MutationObserver(label)
    observer.observe(root.value, { childList: true, subtree: true })
  }
  label()
}

onMounted(observe)
watch(
  () => props.totalRecords > 0,
  () => void nextTick(observe),
)
onBeforeUnmount(() => observer?.disconnect())
</script>

<template>
  <nav v-if="totalRecords > 0" ref="root" :aria-label="t('paging.region')" :data-testid="`${id}-nav`">
    <SPaginator
      :id="id"
      :total-records="totalRecords"
      :rows-per-page="rowsPerPage"
      :rows-per-page-options="rowsPerPageOptions ?? [10, 20, 50]"
      :current-page="currentPage"
      @update:current-page="(page: number) => emit('update:currentPage', page)"
      @update:rows-per-page="(rows: number) => emit('update:rowsPerPage', rows)"
    />
  </nav>
</template>
