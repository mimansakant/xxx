#!/bin/sh
# Builds the Budget Service with Cloud Build and deploys it to Cloud Run,
# with a Cloud Storage bucket mounted as the JSON datastore.
#
# Usage (from the repository root, e.g. in Google Cloud Shell):
#   PROJECT_ID=my-project ./deploy/deploy-cloud-run.sh
#
# Optional overrides: REGION (default us-east1), SERVICE (default
# budget-service), BUCKET (default PROJECT_ID-budget-data).
set -eu

: "${PROJECT_ID:?Set PROJECT_ID to your GCP project id}"
REGION="${REGION:-us-east1}"
SERVICE="${SERVICE:-budget-service}"
BUCKET="${BUCKET:-${PROJECT_ID}-budget-data}"

gcloud config set project "$PROJECT_ID"

echo "Enabling required APIs..."
gcloud services enable run.googleapis.com cloudbuild.googleapis.com \
  artifactregistry.googleapis.com storage.googleapis.com

echo "Creating the data bucket if it doesn't exist..."
if ! gcloud storage buckets describe "gs://$BUCKET" >/dev/null 2>&1; then
  gcloud storage buckets create "gs://$BUCKET" --location="$REGION" \
    --uniform-bucket-level-access
fi

# Cloud Run runs as the default compute service account unless told
# otherwise; it needs read/write access to the bucket.
PROJECT_NUMBER=$(gcloud projects describe "$PROJECT_ID" \
  --format='value(projectNumber)')
RUN_SA="${PROJECT_NUMBER}-compute@developer.gserviceaccount.com"
gcloud storage buckets add-iam-policy-binding "gs://$BUCKET" \
  --member="serviceAccount:$RUN_SA" --role=roles/storage.objectUser >/dev/null

echo "Building and deploying (this takes a few minutes)..."
# --max-instances=1: the datastore uses an in-process lock, so all requests
# must reach the same instance for reads and writes to stay consistent.
gcloud run deploy "$SERVICE" \
  --source . \
  --region "$REGION" \
  --allow-unauthenticated \
  --max-instances 1 \
  --memory 512Mi \
  --execution-environment gen2 \
  --add-volume name=budget-data,type=cloud-storage,bucket="$BUCKET" \
  --add-volume-mount volume=budget-data,mount-path=/app/data

URL=$(gcloud run services describe "$SERVICE" --region "$REGION" \
  --format='value(status.url)')
echo
echo "Deployed: $URL"
echo "Try: curl -H 'X-API-Key: <client api key>' $URL/budget/<budgetId>"
