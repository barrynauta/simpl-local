<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import InputText from 'primevue/inputtext'
import { api, errorText } from '../api'
import { keycloak } from '../auth'
import type { OnboardingRequest, Ref } from '../types'
import ErrorBox from '../components/ErrorBox.vue'

const router = useRouter()
const types = ref<Ref[]>([])
const organization = ref('')
const contactEmail = ref('')
const participantType = ref('')
const error = ref('')
const busy = ref(false)
onMounted(async () => {
  try {
    types.value = await api<Ref[]>('GET', '/v1/participantTypes')
  } catch (e) {
    error.value = errorText(e)
  }
})
/** Only creates the request (IN_PROGRESS) and opens its detail page; submitting is a separate step (D9). */
async function create() {
  error.value = ''
  busy.value = true
  try {
    const created = await api<OnboardingRequest>('POST', '/tier1/v2/onboardingRequests', {
      organization: organization.value.trim(),
      contactEmail: contactEmail.value.trim(),
      participantType: { value: participantType.value },
    })
    // the APPLICANT role may just have been assigned: refresh the token so it carries the role
    await keycloak.updateToken(-1).catch(() => undefined)
    await router.push(`/onboarding/application/onboarding-requests/${created.id}`)
  } catch (e) {
    error.value = errorText(e)
  } finally {
    busy.value = false
  }
}
</script>
<template>
  <div class="card max-w-xl">
    <h1 class="mb-4 text-xl font-semibold">New onboarding request</h1>
    <ErrorBox :message="error" />
    <form class="flex flex-col gap-3" @submit.prevent="create">
      <div>
        <label class="label" for="organization">Organisation name</label>
        <InputText
          id="organization"
          v-model="organization"
          class="input w-full"
          maxlength="255"
          required
          data-testid="organization"
        />
      </div>
      <div>
        <label class="label" for="contactEmail">Organisation contact email</label>
        <InputText
          id="contactEmail"
          v-model="contactEmail"
          type="email"
          class="input w-full"
          maxlength="255"
          required
          data-testid="contact-email"
        />
      </div>
      <div>
        <label class="label" for="participantType">Participant type</label>
        <select
          id="participantType"
          v-model="participantType"
          class="input w-full"
          required
          data-testid="participant-type"
        >
          <option disabled value="">Choose a participant type</option>
          <option v-for="t in types" :key="t.id" :value="t.value">{{ t.label }}</option>
        </select>
      </div>
      <div>
        <button type="submit" class="btn-primary" :disabled="busy" data-testid="create-submit">Create</button>
      </div>
    </form>
  </div>
</template>
