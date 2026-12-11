<script setup lang="ts">
import { computed, ref } from 'vue'
import { t } from '../lib/texts'
import { isValidReason, REASON_MAX } from '../lib/validation'

// A required reason of 20 to 2000 characters, not only spaces (m28). The error shows once the field is
// left too short, linked with aria-describedby (OFFB-18 AC9).
const props = defineProps<{ modelValue: string; id: string; labelKey: string; helpKey: string; errorKey: string }>()
const emit = defineEmits<{ 'update:modelValue': [value: string] }>()
const touched = ref(false)
const invalid = computed(() => !isValidReason(props.modelValue))
const showError = computed(() => touched.value && invalid.value)
const describedBy = computed(() => (showError.value ? `${props.id}-help ${props.id}-error` : `${props.id}-help`))
</script>

<template>
  <div class="mt-4 flex flex-col gap-1">
    <label :for="id" class="font-semibold">{{ t(labelKey) }}</label>
    <textarea
      :id="id"
      :value="modelValue"
      rows="3"
      :maxlength="REASON_MAX"
      required
      aria-required="true"
      :aria-invalid="showError ? 'true' : 'false'"
      :aria-describedby="describedBy"
      class="w-full rounded border border-gray-600 p-2 focus:outline-none focus-visible:ring-2 focus-visible:ring-blue-700"
      @input="emit('update:modelValue', ($event.target as HTMLTextAreaElement).value)"
      @blur="touched = true"
    />
    <p :id="`${id}-help`" class="text-sm text-gray-700">{{ t(helpKey) }}</p>
    <p v-if="showError" :id="`${id}-error`" class="text-sm font-semibold text-red-800" data-reason-error>{{ t(errorKey) }}</p>
  </div>
</template>
