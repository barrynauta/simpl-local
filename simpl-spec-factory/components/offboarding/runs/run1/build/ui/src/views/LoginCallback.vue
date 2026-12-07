<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { completeLogin } from '../auth'
import { t } from '../texts'

const router = useRouter()
const failed = ref(false)
onMounted(async () => {
  try { await router.replace(await completeLogin()) } catch { failed.value = true }
})
</script>

<template>
  <p role="status">{{ failed ? t('offb.error.authenticationRequired') : t('participants.list.loading') }}</p>
</template>
