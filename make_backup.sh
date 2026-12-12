#!/bin/bash
OUT="/storage/emulated/0/Download/airpay_FULL_CODE.txt"
echo "=== AIRPAY MASTER BACKUP ===" > "$OUT"
for f in main.py requirements.txt app/src/main/AndroidManifest.xml app/src/main/java/com/airpay/app/*.kt; do
    echo -e "\n\n==================== FILE: $f ====================\n" >> "$OUT"
    cat "$f" >> "$OUT"
done
echo "Backup saved to Download/airpay_FULL_CODE.txt"
