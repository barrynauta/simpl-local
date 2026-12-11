import { downloadLatest, downloadVersion, type SchemaType } from '../api/schemas';
import { errorMessage } from '../api/messages';
import { t } from '../i18n';
import { useNotifications } from '../stores/notifications';
import { latestFileName, saveFile, versionFileName } from './download';

/** D35: downloads the latest content (no version) or one version, and reports the result. */
export async function downloadSchema(
  name: string,
  schemaType: SchemaType,
  version?: string,
): Promise<boolean> {
  const notifications = useNotifications();
  try {
    if (version === undefined) {
      saveFile(await downloadLatest(name, schemaType), latestFileName(name));
      notifications.push('success', t('download.successSummary'), t('download.latestSuccess', { name }));
    } else {
      saveFile(await downloadVersion(name, version, schemaType), versionFileName(name, version));
      notifications.push(
        'success',
        t('download.successSummary'),
        t('download.versionSuccess', { name, version }),
      );
    }
    return true;
  } catch (error) {
    notifications.push('error', t('download.errorSummary'), errorMessage(error).lines.join(' '));
    return false;
  }
}
