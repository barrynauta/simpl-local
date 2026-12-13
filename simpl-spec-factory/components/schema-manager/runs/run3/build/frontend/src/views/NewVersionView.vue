<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { SButton } from '@simpl/vue-components'
import { createVersion, type SchemaType } from '@/api/schemas'
import { useSessionStore } from '@/stores/session'
import { useProblem } from '@/composables/useProblem'
import { MAX_TEXT_LENGTH, isTurtleFile } from '@/utils/validation'
import type { UiMessage } from '@/api/problems'
import ProblemBox from '@/components/ProblemBox.vue'

/** New version form (D14): changelog and file; the schema type comes from the schema being viewed. */
const props = defineProps<{ name: string }>()
const { t } = useI18n()
const route = useRoute()
const router = useRouter()
const session = useSessionStore()
const describe = useProblem()

const schemaType = computed<SchemaType>(() => (route.query.schemaType === 'SEARCH' ? 'SEARCH' : 'RESOURCE'))
const changelog = ref('')
const file = ref<File | null>(null)
const touched = reactive<Record<string, boolean>>({})
const submitting = ref(false)
const problem = ref<UiMessage | null>(null)

const errors = computed(() => {
  const result: Record<string, string> = {}
  if (!changelog.value.trim()) result.changelog = t('validation.required')
  else if (changelog.value.length > MAX_TEXT_LENGTH)
    result.changelog = t('validation.tooLong', { max: MAX_TEXT_LENGTH })
  if (!file.value) result.file = t('validation.required')
  else if (!isTurtleFile(file.value)) result.file = t('validation.fileExtension')
  return result
})
const valid = computed(() => Object.keys(errors.value).length === 0)
// SIMPL-32808 (AC4): once the user has worked on the form, every missing field shows its
// message, also the file the user never opened; the submit button stays disabled until valid.
const started = computed(() => !!(touched.changelog || touched.file))

function onFile(event: Event): void {
  file.value = (event.target as HTMLInputElement).files?.[0] ?? null
  touched.file = true
}

function back(): void {
  void router.push({ name: 'schema', params: { name: props.name }, query: { schemaType: schemaType.value } })
}

async function submit(): Promise<void> {
  Object.assign(touched, { changelog: true, file: true })
  if (!valid.value || !file.value || !session.isAdmin) return
  submitting.value = true
  problem.value = null
  try {
    const result = await createVersion(props.name, schemaType.value, changelog.value, file.value)
    await router.push({
      name: 'schema',
      params: { name: props.name },
      query: { schemaType: schemaType.value, versionCreated: result.version },
    })
  } catch (error) {
    problem.value = describe(error, 'newVersion')
  } finally {
    submitting.value = false
  }
}

defineExpose({ changelog, file, submit, errors })
</script>

<template>
  <section class="flex max-w-2xl flex-col gap-4">
    <h1 class="text-2xl font-semibold">{{ t('newVersion.heading', { name }) }}</h1>
    <ProblemBox v-if="problem" :message="problem" />
    <form class="flex flex-col gap-4" novalidate data-testid="version-form" @submit.prevent="submit">
      <label class="flex flex-col gap-1">
        <span>{{ t('newVersion.changelog') }} *</span>
        <textarea
          v-model="changelog"
          data-testid="field-changelog"
          class="rounded border p-2"
          rows="3"
          :aria-invalid="!!(started && errors.changelog)"
          @blur="touched.changelog = true"
        />
        <small v-if="started && errors.changelog" class="text-red-700" data-testid="error-changelog">
          {{ errors.changelog }}
        </small>
      </label>
      <label class="flex flex-col gap-1">
        <span>{{ t('newVersion.file') }} *</span>
        <input
          type="file"
          accept=".ttl,text/turtle"
          data-testid="field-file"
          aria-describedby="version-file-error"
          :aria-invalid="!!(started && errors.file)"
          @change="onFile"
          @blur="touched.file = true"
        />
        <small
          v-if="started && errors.file"
          id="version-file-error"
          class="text-red-700"
          role="alert"
          data-testid="error-file"
          >{{ errors.file }}</small
        >
      </label>
      <div class="flex gap-2">
        <SButton type="submit" data-testid="submit" :disabled="submitting || !valid || !session.isAdmin">
          {{ t('newVersion.submit') }}
        </SButton>
        <SButton type="button" variant="outline" data-testid="cancel" @click="back">
          {{ t('newVersion.cancel') }}
        </SButton>
      </div>
    </form>
  </section>
</template>
