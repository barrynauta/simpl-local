<script setup lang="ts">
import Dialog from 'primevue/dialog'
defineProps<{ visible: boolean; title: string; confirmLabel: string; danger?: boolean; disabled?: boolean }>()
const emit = defineEmits<{ confirm: []; cancel: [] }>()
</script>

<template>
  <Dialog :visible="visible" modal :header="title" :closable="true" @update:visible="(v: boolean) => !v && emit('cancel')">
    <div data-testid="confirm-dialog"><slot /></div>
    <template #footer>
      <button class="btn" data-testid="confirm-cancel" @click="emit('cancel')">Cancel</button>
      <button :class="['btn', danger ? 'btn-danger' : 'btn-primary']" :disabled="disabled" data-testid="confirm-ok" @click="emit('confirm')">{{ confirmLabel }}</button>
    </template>
  </Dialog>
</template>
