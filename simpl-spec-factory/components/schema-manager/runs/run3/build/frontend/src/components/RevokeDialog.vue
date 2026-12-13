<script setup lang="ts">
import { SButton, SModal } from '@simpl/vue-components'
import { useI18n } from 'vue-i18n'

/** Confirmation popup before a revoke (D33): Cancel does nothing, Confirm revokes. */
const props = defineProps<{ name: string; busy?: boolean }>()
const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ confirm: [] }>()
const { t } = useI18n()

function cancel(): void {
  visible.value = false
}
</script>

<template>
  <SModal id="revoke-dialog" v-model="visible" :title="t('revoke.dialogTitle')" width="small">
    <p data-testid="revoke-question">{{ t('revoke.question', { name: props.name }) }}</p>
    <template #footer>
      <div class="flex justify-end gap-2">
        <SButton data-testid="revoke-cancel" variant="outline" @click="cancel">{{
          t('revoke.cancel')
        }}</SButton>
        <SButton data-testid="revoke-confirm" severity="danger" :disabled="busy" @click="emit('confirm')">
          {{ t('revoke.confirm') }}
        </SButton>
      </div>
    </template>
  </SModal>
</template>
