<script setup lang="ts">
const props = defineProps<{ page: number; totalPages: number; totalElements: number }>();
const emit = defineEmits<{ go: [page: number] }>();
</script>

<template>
  <nav class="flex items-center gap-2 mt-3 text-sm" aria-label="Pagination" data-testid="pager">
    <button
      type="button"
      class="btn-secondary"
      :disabled="props.page <= 0"
      aria-label="Previous page"
      data-testid="page-prev"
      @click="emit('go', props.page - 1)"
    >
      Previous
    </button>
    <span data-testid="page-info"
      >Page {{ props.totalPages === 0 ? 0 : props.page + 1 }} of {{ props.totalPages }} ({{
        props.totalElements
      }}
      onboarding requests)</span
    >
    <button
      type="button"
      class="btn-secondary"
      :disabled="props.page + 1 >= props.totalPages"
      aria-label="Next page"
      data-testid="page-next"
      @click="emit('go', props.page + 1)"
    >
      Next
    </button>
  </nav>
</template>
