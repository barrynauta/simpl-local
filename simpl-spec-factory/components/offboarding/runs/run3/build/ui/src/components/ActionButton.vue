<script setup lang="ts">
import { computed, ref } from 'vue'
import { btn, btnDanger, btnDisabled } from '../ui'

const props = defineProps<{
  label: string
  ariaLabel?: string
  reason?: string | null
  testid: string
  danger?: boolean
}>()
const emit = defineEmits<{ (e: 'activate'): void }>()

let counter = 0
const uid = `reason-${++counter}-${Math.random().toString(36).slice(2, 8)}`
const hover = ref(false)
const focused = ref(false)
const dismissed = ref(false)
const disabled = computed(() => !!props.reason)
const shown = computed(() => disabled.value && (hover.value || focused.value) && !dismissed.value)

function onClick() {
  if (disabled.value) return
  emit('activate')
}
function leave() {
  hover.value = false
  if (!focused.value) dismissed.value = false
}
</script>

<template>
  <span class="relative inline-block" @mouseenter="hover = true" @mouseleave="leave">
    <button
      type="button"
      :data-testid="testid"
      :aria-label="ariaLabel"
      :aria-disabled="disabled ? 'true' : undefined"
      :aria-describedby="disabled ? uid : undefined"
      :class="[danger ? btnDanger : btn, disabled ? btnDisabled : '']"
      @click="onClick"
      @focus="focused = true"
      @blur="focused = false; dismissed = false"
      @keydown.esc="dismissed = true"
    >
      {{ label }}
    </button>
    <span
      v-if="disabled"
      v-show="shown"
      :id="uid"
      role="tooltip"
      :data-testid="testid + '-reason'"
      class="absolute left-0 top-full z-20 mt-1 w-64 rounded border border-slate-700 bg-slate-900 p-2 text-xs text-white"
    >
      {{ reason }}
    </span>
  </span>
</template>
