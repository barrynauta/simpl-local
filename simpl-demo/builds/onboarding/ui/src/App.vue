<script setup lang="ts">
import { computed } from 'vue';
import { useRoute } from 'vue-router';
import { session, logout, isNotary, isManager, mayUseApplicantPages } from './lib/auth';
import { shell, dismiss } from './lib/ui';
import AccessDenied from './views/AccessDenied.vue';

const route = useRoute();
const denied = computed(() => shell.deniedPath !== '' && shell.deniedPath === route.fullPath);
</script>

<template>
  <div class="min-h-screen flex flex-col" :aria-hidden="shell.modals > 0 ? 'true' : undefined">
    <header class="bg-blue-900 text-white">
      <nav class="mx-auto max-w-6xl flex items-center gap-4 px-4 py-3" aria-label="Main">
        <RouterLink to="/" class="font-semibold text-lg" data-testid="nav-home"
          >Dataspace onboarding</RouterLink
        >
        <template v-if="session.authenticated">
          <RouterLink
            v-if="mayUseApplicantPages()"
            to="/onboarding/application/onboarding-requests"
            class="hover:underline"
            data-testid="nav-my-requests"
            >My onboarding requests</RouterLink
          >
          <RouterLink
            v-if="isNotary()"
            to="/onboarding/administration"
            class="hover:underline"
            data-testid="nav-requests"
            >Onboarding requests</RouterLink
          >
          <RouterLink
            v-if="isManager()"
            to="/onboarding/administration/management/onboarding-procedures"
            class="hover:underline"
            data-testid="nav-templates"
            >Onboarding procedure templates</RouterLink
          >
          <span class="ml-auto text-sm" data-testid="nav-username">{{ session.username }}</span>
          <button type="button" class="btn-secondary" data-testid="logout" @click="logout()">Log out</button>
        </template>
      </nav>
    </header>
    <main class="mx-auto w-full max-w-6xl flex-1 px-4 py-6">
      <AccessDenied v-if="denied" />
      <RouterView v-else :key="route.fullPath" />
    </main>
  </div>
  <div class="fixed top-16 right-4 z-50 flex flex-col gap-2 w-96" aria-live="polite">
    <div
      v-for="n in shell.notices"
      :key="n.id"
      :role="n.kind === 'error' ? 'alert' : 'status'"
      :data-testid="n.kind === 'error' ? 'notice-error' : 'notice-success'"
      :class="[
        'rounded shadow px-4 py-3 text-sm flex gap-2',
        n.kind === 'error'
          ? 'bg-red-50 text-red-900 border border-red-300'
          : 'bg-green-50 text-green-900 border border-green-300',
      ]"
    >
      <span class="flex-1 plain-text">{{ n.text }}</span>
      <button type="button" aria-label="Close message" class="font-bold" @click="dismiss(n.id)">x</button>
    </div>
  </div>
</template>
