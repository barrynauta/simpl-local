<script setup lang="ts">
import { t } from '../texts'

defineProps<{ status: string; withNote?: boolean }>()
</script>

<template>
  <span data-testid="status-badge" :data-status="status">
    <span
      class="inline-block rounded border px-2 py-0.5 text-sm"
      :class="{
        'border-green-800 bg-green-50 text-green-900': status === 'ACTIVE',
        'border-amber-800 bg-amber-50 text-amber-900': status === 'OFFBOARDING',
        'border-gray-700 bg-gray-100 text-gray-900': status === 'OFFBOARDED',
      }"
      >{{ t(`participants.status.${status}`) }}</span
    >
    <span v-if="withNote && status === 'OFFBOARDING'" class="block text-xs text-gray-700" data-testid="status-note">{{ t('participants.status.OFFBOARDING.note') }}</span>
  </span>
</template>
