#!/usr/bin/env bash
# Boucle de dev : à chaque sauvegarde d'un fichier de app/src, recompile, réinstalle et relance l'app
# sur l'appareil adb connecté (téléphone ou émulateur). Ctrl+C pour arrêter.
set -uo pipefail
source "$(dirname "$0")/env.sh"

if ! adb get-state >/dev/null 2>&1; then
  echo "Aucun appareil adb. Lance scripts/emulator.sh, ou connecte ton téléphone (voir README)." >&2
  exit 1
fi

stamp=$(mktemp)
deploy() {
  touch "$stamp"
  echo "▶ $(date +%H:%M:%S) build + install…"
  if ./gradlew installDebug -q --console=plain; then
    adb shell am start -n dev.me.app/.MainActivity >/dev/null && echo "✓ app relancée"
  else
    echo "✗ échec de compilation, corrige et sauvegarde à nouveau"
  fi
}

deploy
while true; do
  sleep 1
  if [ -n "$(find app/src app/build.gradle.kts gradle/libs.versions.toml -newer "$stamp" -type f -print -quit)" ]; then
    deploy
  fi
done
