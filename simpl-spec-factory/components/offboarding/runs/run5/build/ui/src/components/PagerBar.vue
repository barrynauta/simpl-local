<script setup lang="ts">
import { t } from '../lib/texts'

// P10, U22, U24: Previous and Next with "Page n of m" between them; at the ends the button stays
// focusable, aria-disabled, described by the page text.
const props = defineProps<{ page: number; pageCount: number }>()
const emit = defineEmits<{ go: [page: number] }>()
function previous() {
  if (props.page > 1) emit('go', props.page - 1)
}
function next() {
  if (props.page < props.pageCount) emit('go', props.page + 1)
}
const btn = 'rounded border border-gray-600 px-3 py-1.5 text-sm focus:outline-none focus-visible:ring-2 focus-visible:ring-blue-700 aria-disabled:cursor-not-allowed aria-disabled:bg-gray-100 aria-disabled:text-gray-700'
</script>

<template>
  <nav class="mt-4 flex items-center gap-3" aria-labelledby="pager-status">
    <button type="button" :class="btn" :aria-disabled="page <= 1 ? 'true' : undefined" :aria-describedby="page <= 1 ? 'pager-status' : undefined" @click="previous">
      {{ t('participants.pager.previous') }}
    </button>
    <span id="pager-status" data-pager-status>{{ t('participants.pager.status', { page, pageCount }) }}</span>
    <button type="button" :class="btn" :aria-disabled="page >= pageCount ? 'true' : undefined" :aria-describedby="page >= pageCount ? 'pager-status' : undefined" @click="next">
      {{ t('participants.pager.next') }}
    </button>
  </nav>
</template>
