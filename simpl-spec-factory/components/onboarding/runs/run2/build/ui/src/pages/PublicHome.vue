<script setup lang="ts">
import { login } from '../auth'
</script>

<template>
  <!-- D66: one public page with the title, a short text and one button that starts the Keycloak login. -->
  <section class="card max-w-2xl mx-auto space-y-4 text-center">
    <h1 class="text-2xl font-semibold">Join the Simpl data space</h1>
    <p data-testid="onboarding-summary">
      Onboarding is how an organisation becomes a participant of the data space. You log in or register, fill in an
      onboarding request for your organisation, add the documents the procedure asks for and submit it. A notary
      reviews the request and approves or rejects it. You can follow the status of your request here at any time.
    </p>
    <button class="btn btn-primary text-base px-5 py-2" data-testid="access-portal" @click="login('/landing')">Access the onboarding portal</button>
  </section>
</template>
