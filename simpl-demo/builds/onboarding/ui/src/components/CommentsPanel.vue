<script setup lang="ts">
import { computed, ref } from 'vue';
import { api, errorText } from '../lib/api';
import { formatDate } from '../lib/labels';
import { notify } from '../lib/ui';
import type { Comment } from '../lib/types';

const props = defineProps<{ requestId: string; comments: Comment[]; enabled: boolean }>();
const emit = defineEmits<{ added: [] }>();
const text = ref('');
const busy = ref(false);
const sorted = computed(() =>
  [...props.comments].sort((a, b) => (b.creationTimestamp ?? '').localeCompare(a.creationTimestamp ?? '')),
);
const canSend = computed(
  () => props.enabled && text.value.trim().length > 0 && text.value.length <= 5000 && !busy.value,
);

async function send(): Promise<void> {
  busy.value = true;
  try {
    await api('POST', `/v1/onboardingRequests/${props.requestId}/comments`, { content: text.value });
    text.value = '';
    emit('added');
  } catch (e) {
    notify(errorText(e), 'error');
  } finally {
    busy.value = false;
  }
}
</script>

<template>
  <section class="card" data-testid="comments">
    <h2 id="comments-heading" class="text-lg font-semibold mb-2">Comments</h2>
    <label for="comment-text" class="label">Comment</label>
    <textarea
      id="comment-text"
      v-model="text"
      class="input"
      rows="3"
      maxlength="5000"
      :disabled="!enabled"
      data-testid="comment-input"
    ></textarea>
    <div class="mt-2">
      <button type="button" class="btn-primary" :disabled="!canSend" data-testid="comment-add" @click="send">
        Add comment
      </button>
    </div>
    <p v-if="sorted.length === 0" class="text-sm text-slate-500 mt-3">No comments yet.</p>
    <ul class="mt-3 space-y-2" data-testid="comment-list">
      <li
        v-for="c in sorted"
        :key="c.id"
        class="border-l-4 border-slate-300 pl-3"
        data-testid="comment-entry"
      >
        <div class="text-xs text-slate-600">
          <span class="font-semibold" data-testid="comment-author">{{ c.author }}</span>
          <span class="ml-2" data-testid="comment-date">{{ formatDate(c.creationTimestamp) }}</span>
        </div>
        <p class="plain-text text-sm" data-testid="comment-content">{{ c.content }}</p>
      </li>
    </ul>
  </section>
</template>
