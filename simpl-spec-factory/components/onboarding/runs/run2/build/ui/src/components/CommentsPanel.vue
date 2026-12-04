<script setup lang="ts">
import { ref } from 'vue'
import { api, errorText, type Comment, type OnboardingRequest } from '../api'
import { fmt } from '../labels'

// Plain text comments (D25): rendered with text interpolation, never as HTML.
const props = defineProps<{ requestId: string; comments: Comment[]; enabled: boolean }>()
const emit = defineEmits<{ updated: [r: OnboardingRequest] }>()
const text = ref('')
const error = ref('')
const busy = ref(false)

async function add() {
  error.value = ''
  busy.value = true
  try {
    const r = await api.post<OnboardingRequest>(`/v1/onboardingRequests/${props.requestId}/comments`, { content: text.value })
    text.value = ''
    emit('updated', r)
  } catch (e) {
    error.value = errorText(e)
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <section class="card space-y-3" data-testid="comments">
    <h2 class="font-semibold">Comments</h2>
    <div class="space-y-2">
      <textarea v-model="text" class="field h-24" maxlength="5000" :disabled="!enabled || busy" placeholder="Write a comment" data-testid="comment-input"></textarea>
      <div class="flex justify-end">
        <button class="btn btn-primary" :disabled="!enabled || busy || !text.trim()" data-testid="comment-submit" @click="add">Add comment</button>
      </div>
      <p v-if="error" class="error">{{ error }}</p>
    </div>
    <ul class="space-y-2">
      <li v-for="c in comments" :key="c.id" class="rounded border border-slate-200 p-2" data-testid="comment">
        <div class="text-xs text-slate-500"><span data-testid="comment-author">{{ c.author }}</span> · {{ fmt(c.creationTimestamp) }}</div>
        <p class="whitespace-pre-wrap text-sm" data-testid="comment-content">{{ c.content }}</p>
      </li>
      <li v-if="comments.length === 0" class="text-sm text-slate-500">No comments yet.</li>
    </ul>
  </section>
</template>
