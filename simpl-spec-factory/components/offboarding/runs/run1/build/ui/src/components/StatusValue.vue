<script setup lang="ts">
import { t } from '../texts'

/** P7: Offboarding is never shown as final. */
defineProps<{ status?: string }>()
const mark: Record<string, string> = { ACTIVE: 'bg-green-600', OFFBOARDING: 'bg-amber-500', OFFBOARDED: 'bg-slate-500' }
</script>

<template>
  <span v-if="status" class="inline-flex flex-col">
    <span class="inline-flex items-center gap-2">
      <span aria-hidden="true" :class="['inline-block h-2 w-2 rounded-full', mark[status] ?? 'bg-slate-300']"></span>
      <span>{{ t('participants.status.' + status) }}</span>
    </span>
    <span v-if="status === 'OFFBOARDING'" class="text-xs text-slate-600">{{ t('participants.status.OFFBOARDING.note') }}</span>
  </span>
</template>
