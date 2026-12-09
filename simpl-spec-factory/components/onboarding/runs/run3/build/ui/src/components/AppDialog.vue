<script setup lang="ts">
import Dialog from 'primevue/dialog';
import { onBeforeUnmount, watch } from 'vue';
import { shell } from '../lib/ui';

defineProps<{ header: string; testid?: string }>();
const visible = defineModel<boolean>('visible', { required: true });
let counted = false;
function track(v: boolean): void {
  if (v && !counted) {
    shell.modals++;
    counted = true;
  } else if (!v && counted) {
    shell.modals--;
    counted = false;
  }
}
watch(visible, track, { immediate: true });
onBeforeUnmount(() => track(false));
</script>

<template>
  <Dialog v-model:visible="visible" modal :header="header" :draggable="false" :data-testid="testid">
    <slot />
    <template #footer>
      <slot name="footer" />
    </template>
  </Dialog>
</template>
