<script setup lang="ts">
import Dialog from 'primevue/dialog'
import type { EidasAttribute } from '../api'
// eIDAS values are plain text (D25).
defineProps<{ visible: boolean; attributes: EidasAttribute[]; error?: string }>()
const emit = defineEmits<{ close: [] }>()
</script>

<template>
  <Dialog :visible="visible" modal header="eIDAS data" @update:visible="(v: boolean) => !v && emit('close')">
    <p v-if="error" class="error">{{ error }}</p>
    <table v-else class="tbl" data-testid="eidas-attributes">
      <thead><tr><th>Attribute</th><th>Value</th></tr></thead>
      <tbody>
        <tr v-for="(a, i) in attributes" :key="a.id + i"><td>{{ a.humanReadableName ?? a.friendlyName }}</td><td class="whitespace-pre-wrap">{{ a.value }}</td></tr>
      </tbody>
    </table>
    <template #footer><button class="btn" @click="emit('close')">Close</button></template>
  </Dialog>
</template>
