#!/usr/bin/env bash
set -euo pipefail
root=/opt/autoiot
archive=$1
mode=$2
[[ $mode == manual || $mode == auto ]]
test -r "$root/shared/.env"
exec 9>"$root/deploy.lock"
flock -x 9
if [[ $mode == auto && ! -f "$root/shared/manual-deploy-ok" ]]; then
  echo "Run the first deployment manually before enabling automatic releases." >&2
  exit 1
fi
mkdir -p "$root/releases"
release=$(mktemp -d "$root/releases/release-XXXXXXXX")
tar -xzf "$archive" -C "$release"
compose() {
  docker compose --env-file "$root/shared/.env" -p autoiot-app -f "$1/compose.yaml" "${@:2}"
}
start() {
  compose "$1" up -d --wait --wait-timeout 240 --force-recreate --remove-orphans || return 1
  local port
  port=$(compose "$1" port web 80 | head -1) || return 1
  curl -fsS --max-time 10 "http://127.0.0.1:${port##*:}/" -o /dev/null || return 1
  # Invalid JSON exercises Auth validation without performing a login.
  [[ $(curl -sS --max-time 10 -H 'Content-Type: application/json' --data '{' -o /dev/null -w '%{http_code}' "http://127.0.0.1:${port##*:}/auth/login") == 400 ]]
}
compose "$release" config --quiet
previous=$(readlink -f "$root/current" || true)
if ! start "$release"; then
  compose "$release" ps -a
  if [[ -f "$previous/compose.yaml" ]]; then start "$previous"; fi
  exit 1
fi
ln -sfn "$release" "$root/current.next"
mv -Tf "$root/current.next" "$root/current"
if [[ $mode == manual ]]; then touch "$root/shared/manual-deploy-ok"; fi
