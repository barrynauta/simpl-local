<script setup lang="ts">
import Message from 'primevue/message';
import type { UiMessage } from '../api/messages';

defineProps<{ message: UiMessage }>();
</script>

<template>
  <Message severity="error" data-testid="form-error">
    <strong class="banner-summary">{{ message.summary }}</strong>
    <ul class="mt-1 list-none">
      <li v-for="(line, index) in message.lines" :key="index" class="banner-line">{{ line }}</li>
    </ul>
  </Message>
</template>
