#!/bin/bash
# Copies the notes PDFs into the app's assets and rebuilds notes_index.tsv.
# Usage: tools/copy_notes.sh [/path/to/CET-college/Notes]
set -euo pipefail
cd "$(dirname "$0")/.."
NOTES="${1:-/Users/B0296099/Documents/Learning/CET-college/Notes}"
mkdir -p app/src/main/assets/notes
find "$NOTES" -name '*.pdf' -exec cp {} app/src/main/assets/notes/ \;
swift tools/notes_index.swift "$NOTES" tools/notes_titles.tsv app/src/main/assets/notes_index.tsv
