<script setup lang="ts">
import { computed } from 'vue'
import { t } from '../lib/texts'

// P7: the text carries the meaning; Offboarding is never shown as final.
const props = defineProps<{ status: string; note?: boolean }>()
const classes = computed(() => {
  switch (props.status) {
    case 'ACTIVE':
      return 'border-green-800 bg-green-50 text-green-900'
    case 'OFFBOARDING':
      return 'border-amber-800 bg-amber-50 text-amber-900'
    default:
      return 'border-gray-700 bg-gray-100 text-gray-900'
  }
})
</script>

<template>
  <span class="inline-flex flex-col">
    <span :class="['inline-block w-fit rounded border px-2 py-0.5 text-xs font-semibold', classes]" data-status-badge>{{ t(`participants.status.${status}`) }}</span>
    <span v-if="note && status === 'OFFBOARDING'" class="text-xs text-gray-700">{{ t('participants.status.OFFBOARDING.note') }}</span>
  </span>
</template>
