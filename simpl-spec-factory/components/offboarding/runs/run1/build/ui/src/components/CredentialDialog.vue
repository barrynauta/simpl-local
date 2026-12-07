<script setup lang="ts">
import { computed, ref } from 'vue'
import Dialog from 'primevue/dialog'
import Button from 'primevue/button'
import Textarea from 'primevue/textarea'
import { idp } from '../api'
import { t } from '../texts'

/**
 * The existing credential flows (Revoke, Suspend, Re-activate), kept minimal: the published updateCredential needs a reason
 * (M3). Their own texts are not in the catalogue (U1); only the "Reason" label is local (DEVIATIONS.md).
 */
const props = defineProps<{ credentialId: string; action: 'revoke' | 'suspend' | 'reactivate' }>()
const emit = defineEmits<{ (e: 'done'): void }>()
const visible = ref(true)
const reason = ref('')
const busy = ref(false)
const failed = ref(false)
const target = { revoke: 'REVOKED', suspend: 'SUSPENDED', reactivate: 'VALID' }
const label = computed(() => t('participants.action.' + props.action))
async function submit() {
  busy.value = true
  failed.value = false
  try { await idp.setCredentialStatus(props.credentialId, target[props.action], reason.value.trim()); close() } catch { failed.value = true; busy.value = false }
}
function close() { visible.value = false; emit('done') }
</script>

<template>
  <Dialog :visible="visible" modal :header="label" :closable="false" :close-on-escape="true" @update:visible="(v: boolean) => !v && close()"
    :pt="{ mask: { class: 'fixed inset-0 bg-black/40 flex items-center justify-center z-40' }, root: { class: 'bg-white rounded shadow-xl w-[32rem] max-w-[95vw] p-5' }, header: { class: 'text-lg font-semibold mb-3' } }">
    <p class="mb-2 font-mono text-xs break-all">{{ credentialId }}</p>
    <label for="cred-reason" class="block text-sm font-medium">Reason</label>
    <Textarea id="cred-reason" v-model="reason" rows="3" maxlength="2000" class="mt-1 w-full rounded border border-slate-400 p-2" />
    <p v-if="failed" role="alert" class="mt-2 text-sm text-red-700">{{ t('offb.error.unknown') }}</p>
    <div class="mt-4 flex justify-end gap-2">
      <Button :label="t('offb.confirm.cancel')" class="rounded border border-slate-400 px-3 py-1" @click="close" />
      <Button :label="label" :disabled="busy || !reason.trim()" class="rounded bg-slate-800 px-3 py-1 text-white disabled:opacity-50" @click="submit" />
    </div>
  </Dialog>
</template>
