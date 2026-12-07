<script setup lang="ts">
import { computed, ref } from 'vue'

const props = defineProps<{
  label: string
  ariaLabel?: string
  testid: string
  reason?: string
  disabled?: boolean
  danger?: boolean
}>()
const emit = defineEmits<{ (e: 'activate'): void }>()

const visible = ref(false)
const tipId = computed(() => `tip-${props.testid}`)
const isDisabled = computed(() => !!props.reason || !!props.disabled)

function show() {
  if (props.reason) visible.value = true
}
function hide() {
  visible.value = false
}
function onClick() {
  if (isDisabled.value) {
    if (props.reason) visible.value = !visible.value
    return
  }
  emit('activate')
}
</script>

<template>
  <span class="relative inline-block" @mouseenter="show" @mouseleave="hide">
    <button
      type="button"
      :data-testid="testid"
      :aria-label="ariaLabel"
      :aria-disabled="isDisabled ? 'true' : undefined"
      :aria-describedby="reason ? tipId : undefined"
      class="rounded border px-2 py-1 text-sm focus:outline-2 focus:outline-offset-2 focus:outline-blue-700"
      :class="[
        isDisabled ? 'cursor-not-allowed border-gray-400 bg-gray-100 text-gray-600' : danger ? 'border-red-800 bg-red-700 text-white' : 'border-gray-700 bg-white text-gray-900',
      ]"
      @click="onClick"
      @focus="show"
      @blur="hide"
      @keydown.esc="hide"
    >
      {{ label }}
    </button>
    <span
      v-if="reason"
      v-show="visible"
      :id="tipId"
      role="tooltip"
      :data-testid="`tooltip-${testid}`"
      class="absolute left-0 top-full z-20 mt-1 w-56 rounded bg-gray-900 p-2 text-xs text-white shadow"
    >
      {{ reason }}
    </span>
  </span>
</template>
