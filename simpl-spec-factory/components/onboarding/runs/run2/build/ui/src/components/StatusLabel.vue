<script setup lang="ts">
import { STATUS } from '../labels'
defineProps<{ status: string; requested?: boolean }>()
const colour: Record<string, string> = {
  IN_PROGRESS: 'bg-sky-100 text-sky-900', EVALUATING: 'bg-amber-100 text-amber-900', IN_REVIEW: 'bg-violet-100 text-violet-900',
  APPROVED: 'bg-green-100 text-green-900', REJECTED: 'bg-red-100 text-red-900',
}
</script>

<template>
  <span class="inline-flex flex-wrap items-center gap-1">
    <span :class="['badge', colour[status]]" data-testid="status-label">{{ STATUS[status] ?? status }}</span>
    <span v-if="requested" class="badge bg-orange-100 text-orange-900" data-testid="requested-badge">Additional documents requested</span>
  </span>
</template>
