<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'

defineProps<{ labelledby: string; describedby?: string }>()
const emit = defineEmits<{ (e: 'escape'): void }>()
const box = ref<HTMLElement | null>(null)

const FOCUSABLE =
  'button:not([disabled]), textarea:not([disabled]), input:not([disabled]), select:not([disabled]), a[href], [tabindex]:not([tabindex="-1"])'

function focusables(): HTMLElement[] {
  return Array.from(box.value?.querySelectorAll<HTMLElement>(FOCUSABLE) ?? [])
}

function focusInitial() {
  const el = box.value?.querySelector<HTMLElement>('[data-autofocus]')
  ;(el ?? box.value)?.focus()
}

function onKeydown(e: KeyboardEvent) {
  if (e.key === 'Escape') {
    e.stopPropagation()
    emit('escape')
    return
  }
  if (e.key !== 'Tab') return
  const list = focusables()
  if (!list.length) {
    e.preventDefault()
    box.value?.focus()
    return
  }
  const first = list[0]
  const last = list[list.length - 1]
  const active = document.activeElement
  if (e.shiftKey && (active === first || active === box.value)) {
    e.preventDefault()
    last.focus()
  } else if (!e.shiftKey && active === last) {
    e.preventDefault()
    first.focus()
  } else if (!box.value?.contains(active)) {
    e.preventDefault()
    first.focus()
  }
}

function onFocusIn(e: FocusEvent) {
  if (box.value && e.target instanceof Node && !box.value.contains(e.target)) focusInitial()
}

onMounted(() => document.addEventListener('focusin', onFocusIn))
onBeforeUnmount(() => document.removeEventListener('focusin', onFocusIn))
defineExpose({ focusInitial })
</script>

<template>
  <div class="fixed inset-0 z-50 flex items-center justify-center overflow-auto bg-black/50 p-4">
    <div
      ref="box"
      role="dialog"
      aria-modal="true"
      tabindex="-1"
      data-testid="dialog"
      :aria-labelledby="labelledby"
      :aria-describedby="describedby"
      class="max-h-full w-full max-w-2xl overflow-auto rounded bg-white p-6 shadow-xl"
      @keydown="onKeydown"
    >
      <slot />
    </div>
  </div>
</template>
