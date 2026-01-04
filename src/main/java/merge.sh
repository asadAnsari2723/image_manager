#!/bin/bash

# ===== CONFIG =====
ROOT_DIR="."                  # Folder to scan (current folder)
OUTPUT_FILE="merged.txt"      # Final output file
IGNORE_EXTENSIONS=("jpg" "png" "pdf" "zip" "exe" "sh")  # extensions to ignore
# ==================

# Clear output file
> "$OUTPUT_FILE"

should_ignore() {
  local file="$1"
  for ext in "${IGNORE_EXTENSIONS[@]}"; do
    [[ "$file" == *.$ext ]] && return 0
  done
  return 1
}

export -f should_ignore

find "$ROOT_DIR" -type f ! -name "$OUTPUT_FILE" | while read -r file; do
  if should_ignore "$file"; then
    continue
  fi

  echo -e "\n===============================" >> "$OUTPUT_FILE"
  echo "FILE: $file" >> "$OUTPUT_FILE"
  echo "===============================" >> "$OUTPUT_FILE"

  cat "$file" >> "$OUTPUT_FILE"
done
 
