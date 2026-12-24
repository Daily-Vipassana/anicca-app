#!/usr/bin/env bash
# Writes the iPhone copies of the bell sounds from the Android ones, so both play the same sound.
# iPhone cannot play .ogg, so these are .caf (uncompressed 16-bit, same sample rate and length).
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"
mkdir -p iosApp/Sounds
for name in bowl_start bowl_change; do
  ffmpeg -loglevel error -y -i "app/src/main/res/raw/$name.ogg" -c:a pcm_s16be "iosApp/Sounds/$name.caf"
done
