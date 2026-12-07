#!/bin/sh
set -eu

DATA_DIR="${DATA_DIR:-/data}"
PUID="${PUID:-99}"
PGID="${PGID:-100}"

mkdir -p "$DATA_DIR"

# When started as root (standard on Unraid), match host /mnt/user/appdata ownership and drop privileges
if [ "$(id -u)" = "0" ]; then
  chown -R "${PUID}:${PGID}" "$DATA_DIR"
  exec gosu "${PUID}:${PGID}" "$@"
else
  exec "$@"
fi
