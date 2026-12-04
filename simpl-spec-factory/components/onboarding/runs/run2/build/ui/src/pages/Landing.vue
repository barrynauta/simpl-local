<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { landingRoute } from '../router'
import { errorText } from '../api'

const router = useRouter()
const error = ref('')
onMounted(async () => {
  try {
    await router.replace(await landingRoute())
  } catch (e) {
    error.value = errorText(e)
  }
})
</script>

<template>
  <p v-if="error" class="error">{{ error }}</p>
  <p v-else class="text-slate-500">Loading…</p>
</template>
