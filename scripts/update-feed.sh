#!/usr/bin/env bash
# Prints the update.properties file that installed apps read. Also refuses a release that would confuse them.
#   scripts/update-feed.sh 1.1.1                      checks only, before the slow build
#   scripts/update-feed.sh 1.1.1 dist/tapestry.apk    prints the feed
set -euo pipefail
version=$1
apk=${2:-}
cd "$(dirname "$0")/.."

fail() { echo "::error::$1" >&2; exit 1; }
code() { local major minor patch; IFS=. read -r major minor patch <<< "$1"; echo $((major * 10000 + minor * 100 + patch)); }

client=$(sed -n 's/^version=//p' client/client.properties | tr -d '\r')
[ "$(code "$client")" -le "$(code "$version")" ] || fail "client/client.properties says $client, which is newer than $version."

notes=$(awk -v heading="## $version" '{ sub(/\r$/, "") } $0 == heading { on = 1; next } /^## / { on = 0 } on && /^- / { sub(/^- /, ""); gsub(/\\/, "\\\\"); printf "%s\\n", $0 }' CHANGELOG.md)
[ -n "$notes" ] || fail "CHANGELOG.md has nothing under \"## $version\". Riders see those lines before they download."

# A patch must fit the client that is already on phones, so what that client recorded can't be rewritten later.
if [ "$client" != "$version" ]; then
  git rev-parse -q --verify "refs/tags/v$client" > /dev/null || fail "Client $client was never released, so nothing can be patched. Release v$client first."
  git diff --quiet "v$client" -- client/AndroidManifest.xml client/fixed-files.txt ||
    fail "client/ changed since v$client. Raise the version in client/client.properties to make this a new client."
  moved=$(comm -23 <(git show "v$client:client/resource-ids.txt" | tr -d '\r' | LC_ALL=C sort) <(tr -d '\r' < client/resource-ids.txt | LC_ALL=C sort))
  [ -z "$moved" ] || fail "Resource IDs changed since v$client: $(head -3 <<< "$moved")"
fi

if [ -z "$apk" ]; then
  if [ "$client" = "$version" ]; then echo "$version is a new client. Everyone downloads the APK."; else echo "$version reaches phones on client $client over the air."; fi
  exit 0
fi

printf 'version=%s\ncode=%s\nclient=%s\nsize=%s\nsha256=%s\nnotes=%s\n' \
  "$version" "$(code "$version")" "$(code "$client")" "$(stat -c %s "$apk")" "$(sha256sum < "$apk" | cut -d' ' -f1)" "$notes"
