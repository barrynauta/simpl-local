<script setup lang="ts">
/** Existing credential actions (Revoke, Suspend or Re-activate, Renew) with the reasons of U8 when not available. */
import { computed } from 'vue'
import { t } from '../lib/texts'

const props = defineProps<{ status: string; suspended?: boolean; renew?: boolean; uid: string }>()
const reason = computed(() => props.status === 'OFFBOARDED' ? t('participants.action.disabled.offboarded')
  : props.status === 'OFFBOARDING' ? t('participants.action.disabled.offboarding') : '')
const revokeDisabled = computed(() => props.status === 'OFFBOARDED')
const otherDisabled = computed(() => props.status !== 'ACTIVE')
const padlock = computed(() => props.suspended || props.status === 'OFFBOARDING' ? 'reactivate' : 'suspend')
</script>

<template>
  <span class="inline-flex gap-1">
    <button type="button" class="rounded border px-2 py-1 text-sm aria-disabled:opacity-50" :aria-disabled="revokeDisabled || undefined"
            :title="revokeDisabled ? reason : undefined" :aria-describedby="revokeDisabled ? `${uid}-why` : undefined"
            data-action="revoke">{{ t('participants.action.revoke') }}</button>
    <button type="button" class="rounded border px-2 py-1 text-sm aria-disabled:opacity-50" :aria-disabled="otherDisabled || undefined"
            :title="otherDisabled ? reason : undefined" :aria-describedby="otherDisabled ? `${uid}-why` : undefined"
            :data-action="padlock">{{ t(`participants.action.${padlock}`) }}</button>
    <button v-if="renew" type="button" class="rounded border px-2 py-1 text-sm aria-disabled:opacity-50" :aria-disabled="otherDisabled || undefined"
            :title="otherDisabled ? reason : undefined" :aria-describedby="otherDisabled ? `${uid}-why` : undefined"
            data-action="renew">Renew</button>
    <span v-if="reason" :id="`${uid}-why`" class="sr-only">{{ reason }}</span>
  </span>
</template>
