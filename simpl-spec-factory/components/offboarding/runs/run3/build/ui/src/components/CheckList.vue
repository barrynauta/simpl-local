<script setup lang="ts">
import type { CheckOutcome } from '../types'
import { t } from '../texts'

defineProps<{ checks: CheckOutcome[]; hideWhenEmpty?: boolean }>()

const marks: Record<string, string> = { PASSED: '[ok]', FAILED: '[x]', NOT_POSSIBLE: '[?]', NOT_APPLICABLE: '[-]' }

function help(c: CheckOutcome): string | null {
  if (c.outcome === 'NOT_POSSIBLE') return t(`offb.result.outcome.NOT_POSSIBLE.help.${c.check}`)
  if (c.outcome === 'NOT_APPLICABLE') return t(`offb.result.outcome.NOT_APPLICABLE.help.${c.check}`)
  return null
}
function outcomeText(c: CheckOutcome): string {
  return t(`offb.result.outcome.${c.outcome}`, { activeCount: c.activeCount ?? '?' })
}
</script>

<template>
  <section v-if="checks.length || !hideWhenEmpty" data-testid="checks" class="mt-3">
    <h4 class="font-semibold">{{ t('offb.result.checks.heading') }}</h4>
    <p v-if="!checks.length" data-testid="checks-not-run">{{ t('offb.result.checks.notRun') }}</p>
    <ul v-else class="mt-1 space-y-2">
      <li v-for="c in checks" :key="c.check" :data-testid="'check-' + c.check" :data-outcome="c.outcome">
        <div class="flex flex-wrap gap-x-2">
          <span class="font-medium">{{ t('offb.result.check.' + c.check) }}</span>
          <span aria-hidden="true" class="font-mono">{{ marks[c.outcome] }}</span>
          <span data-testid="check-outcome">{{ outcomeText(c) }}</span>
        </div>
        <p v-if="help(c)" class="text-sm text-slate-700" data-testid="check-help">{{ help(c) }}</p>
      </li>
    </ul>
  </section>
</template>
