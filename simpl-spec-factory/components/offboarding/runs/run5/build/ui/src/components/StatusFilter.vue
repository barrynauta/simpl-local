<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { t } from '../lib/texts'
import { STATUSES } from '../lib/filter'

// Multi-select of the three statuses with removable chips (C15, m32). The toggle's accessible name is the
// filter's aria text followed by its visible text, so it contains what is shown (WCAG 2.5.3, D129).
const props = defineProps<{ modelValue: string[] }>()
const emit = defineEmits<{ 'update:modelValue': [value: string[]] }>()
const open = ref(false)
const root = ref<HTMLElement | null>(null)
const toggle = ref<HTMLButtonElement | null>(null)

const visibleText = computed(() =>
  props.modelValue.length ? props.modelValue.map((s) => t(`participants.status.${s}`)).join(', ') : t('participants.filter.status.all'),
)

function setChecked(status: string, checked: boolean) {
  const next = STATUSES.filter((s) => (s === status ? checked : props.modelValue.includes(s)))
  emit('update:modelValue', [...next])
}
function remove(status: string) {
  emit('update:modelValue', props.modelValue.filter((s) => s !== status))
}
function clear() {
  emit('update:modelValue', [])
}
async function onPopupKeydown(event: KeyboardEvent) {
  if (event.key === 'Escape') {
    event.stopPropagation()
    open.value = false
    await nextTick()
    toggle.value?.focus()
  }
}
function onDocumentClick(event: MouseEvent) {
  if (open.value && root.value && !root.value.contains(event.target as Node)) open.value = false
}
onMounted(() => document.addEventListener('click', onDocumentClick))
onBeforeUnmount(() => document.removeEventListener('click', onDocumentClick))
</script>

<template>
  <div ref="root" class="relative flex flex-wrap items-center gap-2">
    <span id="status-filter-label" class="font-semibold">{{ t('participants.filter.status.label') }}</span>
    <span id="status-filter-aria" class="sr-only">{{ t('participants.filter.status.aria') }}</span>
    <button
      id="status-filter-toggle"
      ref="toggle"
      type="button"
      aria-haspopup="true"
      :aria-expanded="open ? 'true' : 'false'"
      aria-controls="status-filter-options"
      aria-labelledby="status-filter-aria status-filter-text"
      class="inline-flex items-center gap-2 rounded border border-gray-600 bg-white px-3 py-1.5 text-sm focus:outline-none focus-visible:ring-2 focus-visible:ring-blue-700"
      @click.stop="open = !open"
    >
      <span id="status-filter-text">{{ visibleText }}</span>
      <span aria-hidden="true">v</span>
    </button>
    <div
      v-show="open"
      id="status-filter-options"
      role="group"
      aria-labelledby="status-filter-aria"
      class="absolute left-0 top-full z-30 mt-1 flex flex-col gap-1 rounded border border-gray-600 bg-white p-2 shadow"
      @keydown="onPopupKeydown"
      @click.stop
    >
      <label v-for="status in STATUSES" :key="status" class="flex items-center gap-2 px-1 py-0.5">
        <input
          type="checkbox"
          :value="status"
          :checked="modelValue.includes(status)"
          @change="setChecked(status, ($event.target as HTMLInputElement).checked)"
        />
        <span>{{ t(`participants.status.${status}`) }}</span>
      </label>
    </div>
    <ul v-if="modelValue.length" class="flex flex-wrap gap-2" data-filter-chips>
      <li v-for="status in modelValue" :key="status" class="inline-flex items-center gap-1 rounded-full border border-gray-600 bg-gray-50 px-2 py-0.5 text-sm">
        <span>{{ t(`participants.status.${status}`) }}</span>
        <button
          type="button"
          class="rounded px-1 focus:outline-none focus-visible:ring-2 focus-visible:ring-blue-700"
          :aria-label="t('participants.filter.chip.remove.aria', { status: t(`participants.status.${status}`) })"
          @click="remove(status)"
        >
          <span aria-hidden="true">x</span>
        </button>
      </li>
    </ul>
    <button
      v-if="modelValue.length"
      type="button"
      class="text-sm text-blue-800 underline focus:outline-none focus-visible:ring-2 focus-visible:ring-blue-700"
      @click="clear"
    >
      {{ t('participants.filter.clear') }}
    </button>
  </div>
</template>
