import { useI18n } from 'vue-i18n'
import { ApiError } from '@/api/client'
import { problemMessage, type ProblemContext, type UiMessage } from '@/api/problems'

/** Turns any error of an API call into the decided UI message for a context. */
export function useProblem() {
  const { t } = useI18n()
  return (error: unknown, context: ProblemContext): UiMessage => {
    if (error instanceof ApiError) {
      if (error.status === 0) {
        return { kind: 'unknown', title: t('errors.network'), lines: [] }
      }
      return problemMessage(error.problem, context, t, error.status)
    }
    return problemMessage({ detail: String(error) }, context, t)
  }
}
