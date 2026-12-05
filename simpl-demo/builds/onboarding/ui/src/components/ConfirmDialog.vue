<script setup lang="ts">
import AppDialog from './AppDialog.vue';

defineProps<{
  header: string;
  text: string;
  confirmLabel: string;
  danger?: boolean;
  busy?: boolean;
  testid?: string;
}>();
const visible = defineModel<boolean>('visible', { required: true });
const emit = defineEmits<{ confirm: [] }>();
</script>

<template>
  <AppDialog v-model:visible="visible" :header="header" :testid="testid">
    <p class="plain-text">{{ text }}</p>
    <template #footer>
      <button type="button" class="btn-secondary" data-testid="dialog-cancel" @click="visible = false">
        Cancel
      </button>
      <button
        type="button"
        :class="danger ? 'btn-danger' : 'btn-primary'"
        :disabled="busy"
        data-testid="dialog-confirm"
        @click="emit('confirm')"
      >
        {{ confirmLabel }}
      </button>
    </template>
  </AppDialog>
</template>
