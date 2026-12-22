#!/bin/sh
# Builds the duskshine Go core into app/libs/duskshine.aar (needs Go, gomobile and the NDK).
#   DUSKSHINE_SRC  checkout of github.com/maplehugs/duskshine (default: ../duskshine)
set -e
here=$(cd "$(dirname "$0")" && pwd)
src=${DUSKSHINE_SRC:-$here/../duskshine}
mkdir -p "$here/app/libs"
cd "$src"
gomobile bind -target android/arm64,android/amd64 -androidapi 24 \
  -javapkg com.maplehugs.duskshine -o "$here/app/libs/duskshine.aar" ./mobile
