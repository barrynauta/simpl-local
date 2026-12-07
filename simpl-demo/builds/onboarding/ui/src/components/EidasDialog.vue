<script setup lang="ts">
import AppDialog from './AppDialog.vue';
import type { EidasAttribute } from '../lib/types';

defineProps<{ header: string; attributes: EidasAttribute[] }>();
const visible = defineModel<boolean>('visible', { required: true });
</script>

<template>
  <AppDialog v-model:visible="visible" :header="header" testid="eidas-dialog">
    <table class="table" data-testid="eidas-attributes">
      <thead>
        <tr>
          <th scope="col">Attribute</th>
          <th scope="col">Value</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="a in attributes" :key="a.id || a.uri">
          <td>{{ a.humanReadableName || a.friendlyName || a.uri }}</td>
          <td class="plain-text">{{ a.value }}</td>
        </tr>
      </tbody>
    </table>
    <template #footer>
      <button type="button" class="btn-secondary" data-testid="eidas-close" @click="visible = false">
        Close
      </button>
    </template>
  </AppDialog>
</template>
