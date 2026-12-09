<script setup lang="ts">
import { t } from '../lib/texts'
import type { CheckOutcome } from '../lib/api'

// P3: one row per check with its own text and text mark, so outcomes are told apart without colour.
defineProps<{ checks: CheckOutcome[]; heading?: boolean }>()
const MARKS: Record<string, string> = { PASSED: '[ok]', FAILED: '[x]', NOT_POSSIBLE: '[?]', NOT_APPLICABLE: '[-]' }
const COLOURS: Record<string, string> = {
  PASSED: 'text-green-900',
  FAILED: 'text-red-800',
  NOT_POSSIBLE: 'text-amber-900',
  NOT_APPLICABLE: 'text-gray-800',
}
function outcomeText(check: CheckOutcome): string {
  if (check.outcome === 'FAILED') return t('offb.result.outcome.FAILED', { activeCount: check.activeCount ?? 0 })
  return t(`offb.result.outcome.${check.outcome}`)
}
function helpKey(check: CheckOutcome): string | null {
  if (check.outcome === 'NOT_POSSIBLE' || check.outcome === 'NOT_APPLICABLE') return `offb.result.outcome.${check.outcome}.help.${check.check}`
  return null
}
</script>

<template>
  <section class="mt-4">
    <h3 v-if="heading !== false" class="font-semibold">{{ t('offb.result.checks.heading') }}</h3>
    <p v-if="!checks.length" data-checks-not-run>{{ t('offb.result.checks.notRun') }}</p>
    <ul v-else class="mt-1 flex flex-col gap-2">
      <li v-for="check in checks" :key="check.check" class="grid gap-1 sm:grid-cols-2" :data-check="check.check" :data-outcome="check.outcome">
        <span>{{ t(`offb.result.check.${check.check}`) }}</span>
        <span>
          <span :class="['font-semibold', COLOURS[check.outcome]]"><span aria-hidden="true">{{ MARKS[check.outcome] }} </span>{{ outcomeText(check) }}</span>
          <span v-if="helpKey(check)" class="block text-sm text-gray-700">{{ t(helpKey(check)!) }}</span>
        </span>
      </li>
    </ul>
  </section>
</template>
