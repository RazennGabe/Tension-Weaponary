#!/usr/bin/env bash
# Boots a dedicated server with the mod and fails if it doesn't reach "Done" or logs errors that
# point at the mod (missing registry entries, broken tags/recipes, mixin failures, exceptions).
# Usage: server-smoke-test.sh <gradle run task>, e.g. :1.21.4-fabric:runServer
set -uo pipefail
TASK="${1:?gradle run task required}"
RUN_DIR="${RUN_DIR:-run}"
LOG="$(mktemp)"
OVER="$(mktemp -u)"

mkdir -p "$RUN_DIR"
echo "eula=true" > "$RUN_DIR/eula.txt"
cat > "$RUN_DIR/server.properties" <<'PROPS'
online-mode=false
spawn-protection=0
level-type=minecraft\:flat
generator-settings={"layers"\:[{"block"\:"minecraft\:bedrock","height"\:1},{"block"\:"minecraft\:grass_block","height"\:1}],"biome"\:"minecraft\:plains"}
PROPS

# Feed "stop" once the server is up; the timeout is a safety net for hangs.
# (it stops waiting once the server is gone too: one that dies before it is up would leave this waiting for ever)
( sleep 5; while [ ! -e "$OVER" ] && ! grep -q 'Done (' "$LOG" 2>/dev/null; do sleep 2; done; echo stop 2>/dev/null ) \
  | { timeout -k 30 900 ./gradlew "$TASK" --console=plain > "$LOG" 2>&1; echo $? > "$OVER"; }
STATUS=$(cat "$OVER")

# Errors that are only caused by the CI sandbox (no Mojang auth) are ignored, and so is 1.21.1 dev-only
# noise about modded entities having no data fixer (vanilla logs it for every modded entity type).
ERRORS=$(grep -E '/ERROR\]|Exception|MixinApplyError|Mixin apply failed|Registry is already frozen' "$LOG" \
  | grep -viE 'yggdrasil|minecraftservices|UnknownHostException|authlib' \
  | grep -v 'No data fixer registered for arbalests:' || true)

if [ "$STATUS" -eq 124 ] || [ "$STATUS" -eq 137 ]; then
  echo "::error::Server did not shut down after 'stop' (timed out)"; tail -n 50 "$LOG"; exit 1
fi
if ! grep -q 'Done (' "$LOG"; then
  echo "::error::Server did not finish starting (gradle exit $STATUS)"; tail -n 150 "$LOG"; exit 1
fi
if [ -n "$ERRORS" ]; then
  echo "::error::Server logged errors during startup"; echo "$ERRORS"; exit 1
fi
echo "Server started and stopped cleanly."
