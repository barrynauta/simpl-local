<script setup lang="ts">
import { ref } from 'vue'
import Textarea from 'primevue/textarea'
import { api, errorText } from '../api'
import { fmtDate } from '../labels'
import type { Comment } from '../types'
import ErrorBox from './ErrorBox.vue'

const props = defineProps<{ requestId: string; comments: Comment[]; canAdd: boolean }>()
const emit = defineEmits<{ changed: [] }>()
const text = ref('')
const error = ref('')
async function add() {
  error.value = ''
  try {
    await api('POST', `/v1/onboardingRequests/${props.requestId}/comments`, { content: text.value })
    text.value = ''
    emit('changed')
  } catch (e) {
    error.value = errorText(e)
  }
}
</script>
<template>
  <section class="card" data-testid="comments">
    <h2 class="mb-2 font-semibold">Comments</h2>
    <ErrorBox :message="error" />
    <p v-if="!comments.length" class="text-sm text-slate-600">No comments.</p>
    <!-- plain text only (D25): text interpolation, never v-html -->
    <div v-for="c in comments" :key="c.id" class="mb-2 border-b border-slate-200 pb-2" data-testid="comment">
      <div class="text-xs text-slate-600">{{ c.author }} {{ fmtDate(c.creationTimestamp) }}</div>
      <div class="whitespace-pre-wrap text-sm">{{ c.content }}</div>
    </div>
    <div v-if="canAdd" class="mt-2 flex flex-col gap-2">
      <label class="label" for="comment-text">New comment</label>
      <Textarea
        id="comment-text"
        v-model="text"
        class="input"
        rows="3"
        maxlength="5000"
        data-testid="comment-input"
      />
      <div>
        <button class="btn-primary" :disabled="!text.trim()" data-testid="comment-add" @click="add">
          Add comment
        </button>
      </div>
    </div>
  </section>
</template>
