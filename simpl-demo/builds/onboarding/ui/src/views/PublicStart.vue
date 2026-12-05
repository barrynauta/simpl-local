<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { login, session } from '../lib/auth';
import { landingRoute } from '../lib/landing';
import { errorText } from '../lib/api';
import { deny } from '../lib/ui';

const router = useRouter();
const route = useRoute();
const error = ref('');

onMounted(async () => {
  if (!session.authenticated) return;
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
  <section class="card max-w-2xl mx-auto mt-8 text-center" data-testid="public-start">
    <h1 class="text-3xl font-semibold mb-4">Dataspace onboarding</h1>
    <p class="mb-6">
      Apply to join this data space. Log in or register, then create an onboarding request for your
      organisation, upload the documents the onboarding procedure template asks for and submit the request for
      review.
    </p>
    <p v-if="error" role="alert" class="text-red-700 mb-4">{{ error }}</p>
    <button
      type="button"
      class="btn-primary text-base px-5 py-2"
      data-testid="access-portal"
      @click="login(route.path)"
    >
      Access the onboarding portal
    </button>
  </section>
</template>
