<script setup lang="ts">
import { hasRole, keycloak, username } from './auth'
import { APPLICANT_HOME } from './router'
const isNotary = hasRole('NOTARY')
const isManager = hasRole('T2IAA_M')
const isApplicantSide = !isNotary && !isManager
const logout = () => keycloak.logout({ redirectUri: window.location.origin })
</script>

<template>
  <div class="min-h-screen bg-slate-50 text-slate-900">
    <header class="flex items-center gap-4 bg-blue-900 px-4 py-2 text-white">
      <span class="font-semibold">Simpl-Open Onboarding</span>
      <nav class="flex gap-3 text-sm">
        <RouterLink
          v-if="isApplicantSide || hasRole('APPLICANT')"
          :to="APPLICANT_HOME"
          data-testid="nav-my-requests"
          >My onboarding requests</RouterLink
        >
        <RouterLink v-if="isNotary" to="/onboarding/management/onboarding-requests" data-testid="nav-requests"
          >Onboarding requests</RouterLink
        >
        <RouterLink v-if="isManager" to="/onboarding/administration/templates" data-testid="nav-templates"
          >Onboarding procedure templates</RouterLink
        >
        <RouterLink v-if="isManager" to="/onboarding/administration/mime-types" data-testid="nav-mime-types"
          >MIME types</RouterLink
        >
      </nav>
      <span class="ml-auto text-sm" data-testid="current-user">{{ username() }}</span>
      <button class="text-sm underline" data-testid="logout" @click="logout()">Log out</button>
    </header>
    <main class="mx-auto max-w-6xl p-4">
      <RouterView />
    </main>
  </div>
</template>
