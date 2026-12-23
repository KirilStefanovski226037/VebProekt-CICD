#!/usr/bin/env bash
# Builds elaborat.pdf from elaborat.html using the official Playwright image (no local installs needed).
set -euo pipefail
cd "$(dirname "$0")"
docker run --rm -v "$PWD":/doc -w /doc mcr.microsoft.com/playwright/python:v1.66.1-noble \
  sh -c 'pip install -q --break-system-packages playwright==1.66.1 >/dev/null 2>&1 && python render_pdf.py /doc/elaborat.pdf'
