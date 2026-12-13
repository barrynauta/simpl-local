<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { SButton } from '@simpl/vue-components'
import { RESOURCE_TYPES, SCHEMA_TYPES, createSchema, type SchemaType } from '@/api/schemas'
import { useSessionStore } from '@/stores/session'
import { useProblem } from '@/composables/useProblem'
import { MAX_TEXT_LENGTH, SCHEMA_NAME_PATTERN, isTurtleFile } from '@/utils/validation'
import type { UiMessage } from '@/api/problems'
import ProblemBox from '@/components/ProblemBox.vue'

const { t } = useI18n()
const router = useRouter()
const session = useSessionStore()
const describe = useProblem()

const form = reactive({
  name: '',
  title: '',
  description: '',
  schemaType: 'RESOURCE' as SchemaType,
  resourceType: '',
})
const file = ref<File | null>(null)
const touched = reactive<Record<string, boolean>>({})
const submitting = ref(false)
const problem = ref<UiMessage | null>(null)

const errors = computed(() => {
  const result: Record<string, string> = {}
  if (!form.name) result.name = t('validation.required')
  else if (!SCHEMA_NAME_PATTERN.test(form.name)) result.name = t('validation.namePattern')
  if (!form.title.trim()) result.title = t('validation.required')
  else if (form.title.length > MAX_TEXT_LENGTH)
    result.title = t('validation.tooLong', { max: MAX_TEXT_LENGTH })
  if (!form.description.trim()) result.description = t('validation.required')
  else if (form.description.length > MAX_TEXT_LENGTH)
    result.description = t('validation.tooLong', { max: MAX_TEXT_LENGTH })
  if (form.schemaType === 'RESOURCE' && !form.resourceType) result.resourceType = t('validation.required')
  if (!file.value) result.file = t('validation.required')
  else if (!isTurtleFile(file.value)) result.file = t('validation.fileExtension')
  return result
})
const valid = computed(() => Object.keys(errors.value).length === 0)

function onSchemaType(): void {
  // D34: SEARCH clears and disables the resource type.
  if (form.schemaType === 'SEARCH') form.resourceType = ''
}

function onFile(event: Event): void {
  const input = event.target as HTMLInputElement
  file.value = input.files?.[0] ?? null
  touched.file = true
}

async function submit(): Promise<void> {
  Object.assign(touched, { name: true, title: true, description: true, resourceType: true, file: true })
  if (!valid.value || !file.value || !session.isAdmin) return
  submitting.value = true
  problem.value = null
  try {
    await createSchema({
      name: form.name,
      title: form.title,
      description: form.description,
      schemaType: form.schemaType,
      resourceType: form.schemaType === 'RESOURCE' ? form.resourceType : undefined,
      file: file.value,
    })
    await router.push({ name: 'schemas', query: { created: form.name } })
  } catch (error) {
    // D32: stay on the form and show the message at the top.
    problem.value = describe(error, 'createSchema')
  } finally {
    submitting.value = false
  }
}

defineExpose({ form, file, submit, errors })
</script>

<template>
  <section class="flex max-w-2xl flex-col gap-4">
    <h1 class="text-2xl font-semibold">{{ t('create.heading') }}</h1>
    <ProblemBox v-if="problem" :message="problem" />
    <form class="flex flex-col gap-4" novalidate data-testid="create-form" @submit.prevent="submit">
      <label class="flex flex-col gap-1">
        <span>{{ t('create.name') }} *</span>
        <input
          v-model.trim="form.name"
          data-testid="field-name"
          class="rounded border p-2"
          :aria-invalid="!!(touched.name && errors.name)"
          @blur="touched.name = true"
        />
        <small v-if="touched.name && errors.name" class="text-red-700" data-testid="error-name">{{
          errors.name
        }}</small>
      </label>
      <label class="flex flex-col gap-1">
        <span>{{ t('create.title') }} *</span>
        <input
          v-model="form.title"
          data-testid="field-title"
          class="rounded border p-2"
          @blur="touched.title = true"
        />
        <small v-if="touched.title && errors.title" class="text-red-700" data-testid="error-title">{{
          errors.title
        }}</small>
      </label>
      <label class="flex flex-col gap-1">
        <span>{{ t('create.description') }} *</span>
        <textarea
          v-model="form.description"
          data-testid="field-description"
          class="rounded border p-2"
          rows="3"
          @blur="touched.description = true"
        />
        <small
          v-if="touched.description && errors.description"
          class="text-red-700"
          data-testid="error-description"
        >
          {{ errors.description }}
        </small>
      </label>
      <label class="flex flex-col gap-1">
        <span>{{ t('create.schemaType') }} *</span>
        <select
          v-model="form.schemaType"
          data-testid="field-schema-type"
          class="rounded border p-2"
          @change="onSchemaType"
        >
          <option v-for="type in SCHEMA_TYPES" :key="type" :value="type">
            {{ t(`schemaType.${type}`) }}
          </option>
        </select>
      </label>
      <label class="flex flex-col gap-1">
        <span
          >{{ t('create.resourceType') }} <template v-if="form.schemaType === 'RESOURCE'">*</template></span
        >
        <select
          v-model="form.resourceType"
          data-testid="field-resource-type"
          class="rounded border p-2"
          :disabled="form.schemaType === 'SEARCH'"
          @blur="touched.resourceType = true"
        >
          <option value="">{{ t('create.selectResourceType') }}</option>
          <option v-for="type in RESOURCE_TYPES" :key="type" :value="type">
            {{ t(`resourceType.${type}`) }}
          </option>
        </select>
        <small
          v-if="touched.resourceType && errors.resourceType"
          class="text-red-700"
          data-testid="error-resource-type"
        >
          {{ errors.resourceType }}
        </small>
      </label>
      <label class="flex flex-col gap-1">
        <span>{{ t('create.file') }} *</span>
        <input
          type="file"
          accept=".ttl,text/turtle"
          data-testid="field-file"
          aria-describedby="create-file-error"
          :aria-invalid="!!(touched.file && errors.file)"
          @change="onFile"
          @blur="touched.file = true"
        />
        <small
          v-if="touched.file && errors.file"
          id="create-file-error"
          class="text-red-700"
          role="alert"
          data-testid="error-file"
          >{{ errors.file }}</small
        >
      </label>
      <div class="flex gap-2">
        <SButton type="submit" data-testid="submit" :disabled="submitting || !session.isAdmin">
          {{ t('create.submit') }}
        </SButton>
        <SButton
          type="button"
          variant="outline"
          data-testid="cancel"
          @click="router.push({ name: 'schemas' })"
        >
          {{ t('create.cancel') }}
        </SButton>
      </div>
    </form>
  </section>
</template>
