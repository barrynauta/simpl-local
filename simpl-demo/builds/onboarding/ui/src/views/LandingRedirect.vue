<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { landingRoute } from '../lib/landing';
import { errorText } from '../lib/api';
import { deny } from '../lib/ui';

const router = useRouter();
const route = useRoute();
const error = ref('');

onMounted(async () => {
  try {
    const target = await landingRoute();
    if (target) await router.replace(target);
    else deny(route.fullPath);
  } catch (e) {
    error.value = errorText(e);
  }
});
</script>

<template>
  <p v-if="error" role="alert" class="text-red-700">{{ error }}</p>
  <p v-else class="text-slate-500" data-testid="loading">Loading...</p>
</template>
