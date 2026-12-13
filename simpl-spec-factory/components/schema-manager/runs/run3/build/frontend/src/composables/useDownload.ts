import { useI18n } from 'vue-i18n'
import { downloadFileName, fetchContent, type SchemaType } from '@/api/schemas'
import { useNotificationStore } from '@/stores/notifications'
import { saveBlob } from '@/utils/download'
import { useProblem } from './useProblem'

/** Downloads the latest content or one version, with the messages of D35. */
export function useDownload() {
  const { t } = useI18n()
  const notifications = useNotificationStore()
  const describe = useProblem()

  return async (name: string, schemaType: SchemaType, version?: string): Promise<boolean> => {
    try {
      const blob = await fetchContent(name, schemaType, version)
      saveBlob(blob, downloadFileName(name, version))
      notifications.success(
        t('download.successTitle'),
        version ? t('download.versionSuccess', { name, version }) : t('download.latestSuccess', { name }),
      )
      return true
    } catch (error) {
      const message = describe(error, 'download')
      if (message.kind !== 'unauthorized') {
        notifications.error(message.title, message.lines.join(' '))
      }
      return false
    }
  }
}
