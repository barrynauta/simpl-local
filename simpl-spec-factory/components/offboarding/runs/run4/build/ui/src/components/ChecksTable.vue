<script setup lang="ts">
import { t } from '../texts'
import type { CheckOutcome } from '../api/types'

defineProps<{ checks: CheckOutcome[]; onlyNotPossible?: boolean }>()

const MARK: Record<string, string> = { PASSED: '[ok]', FAILED: '[x]', NOT_POSSIBLE: '[?]', NOT_APPLICABLE: '[-]' }

function outcomeText(c: CheckOutcome): string {
  return t(`offb.result.outcome.${c.outcome}`, { activeCount: c.activeCount })
}
function helpText(c: CheckOutcome): string | null {
  if (c.outcome === 'NOT_POSSIBLE' || c.outcome === 'NOT_APPLICABLE') return t(`offb.result.outcome.${c.outcome}.help.${c.check}`)
  return null
}
</script>

<template>
  <div data-testid="checks">
    <h3 class="font-semibold">{{ t('offb.result.checks.heading') }}</h3>
    <p v-if="checks.length === 0" data-testid="checks-not-run">{{ t('offb.result.checks.notRun') }}</p>
    <ul v-else class="space-y-2">
      <template v-for="c in checks" :key="c.check">
        <li v-if="!onlyNotPossible || c.outcome === 'NOT_POSSIBLE'" :data-testid="`check-${c.check}`" :data-outcome="c.outcome" class="flex flex-wrap gap-x-3">
          <span class="font-medium">{{ t(`offb.result.check.${c.check}`) }}</span>
          <span :data-testid="`check-outcome-${c.check}`"><span aria-hidden="true">{{ MARK[c.outcome] }}</span> {{ outcomeText(c) }}</span>
          <span v-if="helpText(c)" class="basis-full text-sm text-gray-700" :data-testid="`check-help-${c.check}`">{{ helpText(c) }}</span>
        </li>
      </template>
    </ul>
  </div>
</template>
