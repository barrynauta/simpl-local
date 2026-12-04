#!/usr/bin/env bash
# Daily logical backup of the onboarding database (decision Q4): pg_dump in custom format, written outside the
# database host (here: the directory given, default ./backups), files older than 30 days removed.
# Usage: scripts/backup.sh [target-dir]   (schedule daily, for example with cron or a Kubernetes CronJob)
set -euo pipefail
cd "$(dirname "$0")/.."
TARGET=${1:-./backups}
mkdir -p "$TARGET"
FILE="$TARGET/onboarding-$(date -u +%Y%m%dT%H%M%SZ).dump"
docker compose -p ob-factory-run1 exec -T postgres pg_dump -U onboarding -d onboarding -Fc > "$FILE"
find "$TARGET" -name 'onboarding-*.dump' -mtime +30 -delete
echo "$FILE"
