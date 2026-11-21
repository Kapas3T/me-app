#!/usr/bin/env bash
# Lance l'émulateur « Me_Pixel » dans une fenêtre WSLg.
# Prérequis (une seule fois) : sudo usermod -aG kvm $USER, puis `wsl --shutdown` côté Windows.
set -euo pipefail
source "$(dirname "$0")/env.sh"
if [ ! -w /dev/kvm ]; then
  echo "Pas d'accès à /dev/kvm. Lance : sudo usermod -aG kvm \$USER  puis redémarre WSL (wsl --shutdown)." >&2
  exit 1
fi
exec emulator -avd Me_Pixel -gpu swiftshader_indirect -no-boot-anim -no-snapshot-save "$@"
