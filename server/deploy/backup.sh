#!/bin/bash
set -euo pipefail
umask 077

backup_dir=/var/backups/s3-estate
install -d -o root -g root -m 0700 "$backup_dir"
archive="$backup_dir/estate-$(date -u +%Y%m%dT%H%M%SZ).tar.gz"
staging=$(mktemp "$backup_dir/.estate-XXXXXXXX.tar.gz")
trap 'rm -f -- "$staging"' EXIT

paths=(
    var/lib/s3-estate/snapshot.json
    var/lib/s3-estate/archive
    etc/s3-estate/tokens.json
)
if [[ -f /var/lib/s3-estate/production/records.json ]]; then
    paths+=(var/lib/s3-estate/production/records.json)
else
    echo 'Warning: production/records.json is absent; this backup does not contain harvesting history.' >&2
fi

tar -czf "$staging" -C / "${paths[@]}"
tar -tzf "$staging" -- "${paths[@]}" >/dev/null
ln -T -- "$staging" "$archive"
