/** Date and time format of every date shown in the UI (local time). */
export const DATE_TIME_FORMAT = 'yyyy-MM-dd HH:mm';
export const DATE_FORMAT = 'yyyy-MM-dd';

export const UNIT_LABELS: Readonly<Record<string, string>> = {
  HOUR: 'Hours',
  DAY: 'Days',
  YEAR: 'Years',
};

export const DOCUMENT_TYPE_LABELS: Readonly<Record<string, string>> = {
  UPLOAD: 'User Upload',
  EIDAS: 'eIDAS document',
};

export const EXECUTION_STATUS_LABELS: Readonly<Partial<Record<string, string>>> = {
  NOT_EXECUTED: 'Not executed',
  IN_PROGRESS: 'In progress',
  SUCCESS: 'Success',
  REJECTED: 'Rejected',
  FAULT: 'Fault',
};

export const RULE_TYPE_LABELS: Readonly<Record<string, string>> = {
  DOCUMENT_PRESENCE_CHECK: 'Presence check',
  DOCUMENT_CONTENT_CHECK: 'Content check',
  COMPOSITE: 'Composite',
  EIDAS: 'eIDAS rule',
};

export function yesNo(value: boolean | undefined): string {
  return value === true ? 'Yes' : 'No';
}
