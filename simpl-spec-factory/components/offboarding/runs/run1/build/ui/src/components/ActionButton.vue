<script setup lang="ts">
import Button from 'primevue/button'
import { t } from '../texts'

/** An action button. A disabled action stays focusable and shows its reason on hover and keyboard focus (P2, U8). */
const props = defineProps<{ label: string; aria?: string; blockedKey?: string; danger?: boolean; uid: string }>()
const emit = defineEmits<{ (e: 'act'): void }>()
function click() { if (!props.blockedKey) emit('act') }
</script>

<template>
  <span class="relative inline-block group">
    <Button
      :label="label"
      :aria-label="aria"
      :aria-disabled="blockedKey ? 'true' : undefined"
      :aria-describedby="blockedKey ? uid + '-why' : undefined"
      :title="blockedKey ? t(blockedKey) : undefined"
      :class="['rounded px-3 py-1 text-sm border', danger ? 'bg-red-700 text-white border-red-700' : 'bg-white border-slate-400 hover:bg-slate-100']"
      @click="click"
    />
    <span
      v-if="blockedKey"
      :id="uid + '-why'"
      role="tooltip"
      class="invisible group-hover:visible group-focus-within:visible absolute left-0 top-full z-10 mt-1 w-64 rounded bg-slate-800 p-2 text-xs text-white"
    >{{ t(blockedKey) }}</span>
  </span>
</template>
