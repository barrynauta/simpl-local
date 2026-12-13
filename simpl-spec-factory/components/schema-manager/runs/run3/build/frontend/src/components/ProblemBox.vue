<script setup lang="ts">
import { SFeedbackMessage } from '@simpl/vue-components'
import type { UiMessage } from '@/api/problems'

/** The message at the top of a form: the title and one line per description (D32). */
defineProps<{ message: UiMessage }>()
</script>

<template>
  <SFeedbackMessage id="form-error" variant="danger">
    <div role="alert" data-testid="problem-box">
      <p class="font-semibold" data-testid="problem-title">{{ message.title }}</p>
      <ul v-if="message.lines.length" class="mt-1 list-disc pl-5">
        <li v-for="(line, index) in message.lines" :key="index" data-testid="problem-line">{{ line }}</li>
      </ul>
    </div>
  </SFeedbackMessage>
</template>
