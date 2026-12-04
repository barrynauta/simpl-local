<script setup lang="ts">
import { STATUS_LABELS } from '../labels'
defineProps<{ value?: string }>()
</script>
<template>
  <span class="rounded bg-slate-200 px-2 py-0.5 text-xs font-medium" data-testid="status-label">{{
    STATUS_LABELS[value ?? ''] ?? value
  }}</span>
</template>
