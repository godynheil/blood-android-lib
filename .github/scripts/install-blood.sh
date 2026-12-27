#!/usr/bin/env bash
# Install the pinned Blood compiler from the upstream GitHub release.
# Usage: install-blood.sh [version]   (default: 0.0.25)
#
# The upstream installer (tools/install/install.sh) verifies SHA-256 against
# SHA256SUMS.txt fail-closed, inspects archive members before extracting, and
# publishes atomically under $HOME/.blood. It only supports macOS arm64,
# Linux x86_64, and Linux arm64 hosts, so this script refuses Windows.
# Locally on Windows, use tools/install/install.ps1 instead.
set -euo pipefail

VER="${1:-0.0.25}"
case "$(uname -sm)" in
  "Darwin arm64"|"Linux x86_64"|"Linux arm64") ;;
  *) echo "blood-install: no prebuilt toolchain for $(uname -sm)" >&2; exit 1 ;;
esac

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

curl -fsSL -o "$WORK/install.sh" \
  "https://raw.githubusercontent.com/anomalyco/blood/v${VER}/tools/install/install.sh"
sh "$WORK/install.sh" --version "$VER"

export PATH="$HOME/.blood/bin:$PATH"
if [ -n "${GITHUB_PATH:-}" ]; then
  echo "$HOME/.blood/bin" >> "$GITHUB_PATH"
fi
echo "installed: $(blood --version)"
