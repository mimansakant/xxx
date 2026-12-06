#!/bin/sh
# Starts the Budget Service inside the container.
#
# BUDGET_DATA_DIR is where the JSON datastore lives. On Cloud Run it is a
# mounted Cloud Storage bucket, so data survives restarts and redeploys.
# Any data file that doesn't exist yet is copied from the starter data baked
# into the image. Existing files are never overwritten.
set -e

mkdir -p "$BUDGET_DATA_DIR"
for seed in /app/seed-data/*.json; do
  name=$(basename "$seed")
  if [ ! -e "$BUDGET_DATA_DIR/$name" ]; then
    echo "Seeding $name"
    cp "$seed" "$BUDGET_DATA_DIR/$name"
  fi
done

exec java -XX:MaxRAMPercentage=75 -jar /app/app.jar
