<script setup lang="ts">
import { statusLabel } from '../lib/labels';

defineProps<{ status?: string; requested?: boolean }>();
</script>

<template>
  <span data-testid="status">{{ statusLabel(status) }}</span>
  <span v-if="requested" class="badge" data-testid="badge-additional-documents"
    >Additional documents requested</span
  >
</template>
