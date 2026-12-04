<script setup lang="ts">
import { session, logout, isNotary, isManager, isApplicantLike } from './auth'
</script>

<template>
  <header class="bg-blue-900 text-white">
    <div class="mx-auto max-w-6xl flex items-center justify-between px-4 py-3">
      <RouterLink to="/" class="font-semibold">Simpl Onboarding</RouterLink>
      <nav v-if="session.authenticated" class="flex items-center gap-4 text-sm">
        <RouterLink v-if="isApplicantLike() && !isNotary() && !isManager()" to="/onboarding/application/onboarding-requests">My onboarding requests</RouterLink>
        <RouterLink v-if="isNotary()" to="/onboarding/administration">Onboarding requests</RouterLink>
        <RouterLink v-if="isManager()" to="/onboarding/administration/management/onboarding-procedures">Onboarding procedures</RouterLink>
        <RouterLink v-if="isManager()" to="/onboarding/administration/management/mime-types">MIME types</RouterLink>
        <span class="opacity-80" data-testid="current-user">{{ session.username }}</span>
        <button class="btn" @click="logout()">Log out</button>
      </nav>
    </div>
  </header>
  <main class="mx-auto max-w-6xl px-4 py-6">
    <RouterView />
  </main>
</template>
