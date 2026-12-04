<script setup lang="ts">
defineProps<{ message?: string }>()
</script>
<template>
  <div v-if="message" class="error" role="alert" data-testid="error-message">{{ message }}</div>
</template>
