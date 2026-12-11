<script setup lang="ts">
import { computed, ref, useId } from 'vue'

// P2: an action that cannot be used now stays focusable, aria-disabled, and shows its reason in a tooltip
// that opens on hover, on keyboard focus and on tap, and can be dismissed with Escape (WCAG 1.4.13).
const props = defineProps<{
  label: string
  ariaLabel?: string
  disabledReason?: string | null
  variant?: 'primary' | 'danger' | 'secondary'
  id?: string
}>()
const emit = defineEmits<{ click: [] }>()

const tipId = `tip-${useId()}`
const hovered = ref(false)
const focused = ref(false)
const tapped = ref(false)
const dismissed = ref(false)
const tooltipVisible = computed(() => !!props.disabledReason && !dismissed.value && (hovered.value || focused.value || tapped.value))

const classes = computed(() => {
  const base = 'inline-flex items-center rounded border px-3 py-1.5 text-sm font-medium focus:outline-none focus-visible:ring-2 focus-visible:ring-offset-1 focus-visible:ring-blue-700'
  if (props.disabledReason) return `${base} cursor-not-allowed border-gray-500 bg-gray-100 text-gray-700`
  if (props.variant === 'danger') return `${base} border-red-800 bg-red-700 text-white hover:bg-red-800`
  if (props.variant === 'primary') return `${base} border-blue-800 bg-blue-700 text-white hover:bg-blue-800`
  return `${base} border-gray-600 bg-white text-gray-900 hover:bg-gray-100`
})

function onClick() {
  if (props.disabledReason) {
    tapped.value = true
    dismissed.value = false
    return
  }
  emit('click')
}
function onKeydown(event: KeyboardEvent) {
  if (event.key === 'Escape' && tooltipVisible.value) {
    dismissed.value = true
    event.stopPropagation()
  }
}
function enter() {
  hovered.value = true
}
function leave() {
  hovered.value = false
  tapped.value = false
  if (!focused.value) dismissed.value = false
}
function onFocus() {
  focused.value = true
}
function onBlur() {
  focused.value = false
  tapped.value = false
  if (!hovered.value) dismissed.value = false
}
</script>

<template>
  <span class="relative inline-block" @mouseenter="enter" @mouseleave="leave">
    <button
      :id="id"
      type="button"
      :class="classes"
      :aria-label="ariaLabel"
      :aria-disabled="disabledReason ? 'true' : undefined"
      :aria-describedby="disabledReason ? tipId : undefined"
      @click="onClick"
      @focus="onFocus"
      @blur="onBlur"
      @keydown="onKeydown"
    >
      {{ label }}
    </button>
    <span
      v-if="disabledReason"
      v-show="tooltipVisible"
      :id="tipId"
      role="tooltip"
      class="absolute left-0 top-full z-20 mt-1 w-64 rounded border border-gray-800 bg-gray-900 px-2 py-1 text-xs text-white shadow"
    >
      {{ disabledReason }}
    </span>
  </span>
</template>
