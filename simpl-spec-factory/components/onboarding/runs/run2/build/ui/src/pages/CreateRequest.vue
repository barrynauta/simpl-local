<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api, errorText, type OnboardingRequest, type Template } from '../api'
import { PARTICIPANT } from '../labels'
import { refreshRoles } from '../auth'

// SIMPL-31308, SIMPL-22684, SIMPL-24286, D14: three inputs; the applicant data comes from the token.
const router = useRouter()
const types = ref<string[]>([])
const loaded = ref(false)
const organization = ref('')
const contactEmail = ref('')
const participantType = ref('')
const error = ref('')
const busy = ref(false)
const EMAIL = /^[^@\s]+@[^@\s]+\.[^@\s]+$/
const valid = computed(() => organization.value.trim().length > 0 && organization.value.length <= 255
  && EMAIL.test(contactEmail.value) && contactEmail.value.length <= 255 && !!participantType.value)

onMounted(async () => {
  try {
    const templates = await api.get<Template[]>('/v1/onboardingProcedureTemplates')
    types.value = templates.map((t) => t.participantType.value!).filter(Boolean)
  } catch {
    // A user without a role cannot list templates (D6): offer the four types; the API checks the template.
    types.value = Object.keys(PARTICIPANT)
  }
  loaded.value = true
})

async function submit() {
  error.value = ''
  busy.value = true
  try {
    const r = await api.post<OnboardingRequest>('/tier1/v2/onboardingRequests', {
      organization: organization.value.trim(), contactEmail: contactEmail.value, participantType: { value: participantType.value },
    })
    await refreshRoles()
    await router.push(`/onboarding/application/onboarding-requests/${r.id}`)
  } catch (e) {
    error.value = errorText(e)
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <section class="card max-w-xl mx-auto space-y-4">
    <h1 class="text-xl font-semibold">New onboarding request</h1>
    <p v-if="loaded && types.length === 0" class="notice" data-testid="not-configured">The onboarding application has not been configured yet. Please try again later</p>
    <form v-else-if="loaded" class="space-y-4" data-testid="create-form" @submit.prevent="submit">
      <label class="block"><span class="label">Organisation name</span>
        <input v-model="organization" class="field" maxlength="255" required data-testid="organization" /></label>
      <label class="block"><span class="label">Organization contact email
        <span class="ml-1 cursor-help text-slate-500" title="This email will be used to contact your organisation once onboarded, and can differ from your own account email." data-testid="contact-email-tooltip">ⓘ</span></span>
        <input v-model="contactEmail" type="email" class="field" maxlength="255" required data-testid="contact-email" /></label>
      <label class="block"><span class="label">Participant type</span>
        <select v-model="participantType" class="field" required data-testid="participant-type">
          <option value="" disabled>Select a participant type</option>
          <option v-for="t in types" :key="t" :value="t">{{ PARTICIPANT[t] }}</option>
        </select></label>
      <p v-if="error" class="error" data-testid="create-error">{{ error }}</p>
      <div class="flex justify-end">
        <button type="submit" class="btn btn-primary" :disabled="!valid || busy" data-testid="create-submit">Submit</button>
      </div>
    </form>
  </section>
</template>
