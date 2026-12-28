#!/bin/zsh

set -e

SCRIPT_DIR="${0:A:h}"
cd "$SCRIPT_DIR"

if [[ ! -d node_modules ]]; then
  echo "Preparando o YouMp3Tube para o primeiro uso..."
  npm install
fi

if [[ ! -x resources/bin/yt-dlp && ! -x .venv/bin/python ]]; then
  echo "Preparando o yt-dlp para este computador..."
  python3 -m venv .venv
  .venv/bin/python -m pip install --upgrade pip yt-dlp
fi

exec npm run desktop
