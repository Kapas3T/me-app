#!/usr/bin/env bash
# Lance l'émulateur « Me_Pixel » dans une fenêtre WSLg.
# Prérequis (une seule fois) : sudo usermod -aG kvm $USER, puis `wsl --shutdown` côté Windows.
set -euo pipefail
source "$(dirname "$0")/env.sh"
if [ ! -w /dev/kvm ]; then
  echo "Pas d'accès à /dev/kvm. Lance : sudo usermod -aG kvm \$USER  puis redémarre WSL (wsl --shutdown)." >&2
  exit 1
fi
if ! emulator -list-avds 2>/dev/null | grep -qx Me_Pixel; then
  echo "L'AVD Me_Pixel n'existe pas. Crée-le avec :" >&2
  echo "  sdkmanager \"system-images;android-36;google_apis;x86_64\"" >&2
  echo "  avdmanager create avd -n Me_Pixel -k \"system-images;android-36;google_apis;x86_64\" -d pixel_8" >&2
  exit 1
fi
# Clavier du PC transmis à l'émulateur : avdmanager crée l'AVD avec hw.keyboard = no.
config="${ANDROID_AVD_HOME:-$HOME/.android/avd}/Me_Pixel.avd/config.ini"
if [ -f "$config" ]; then
  if grep -q '^hw\.keyboard *=' "$config"; then
    sed -i 's/^hw\.keyboard *=.*/hw.keyboard = yes/' "$config"
  else
    echo 'hw.keyboard = yes' >> "$config"
  fi
fi
exec emulator -avd Me_Pixel -gpu swiftshader_indirect -no-boot-anim -no-snapshot-save "$@"
