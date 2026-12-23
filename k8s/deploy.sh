#!/usr/bin/env bash
# Deploys VebProekt into the "vebproekt" namespace of the current kubectl context.
set -euo pipefail
cd "$(dirname "$0")"
NS=vebproekt

kubectl apply -f namespace.yaml

# Create the Secret only if it does not exist yet (never overwrite the DB passwords).
# Values come from ../.env if present, otherwise random passwords are generated.
if ! kubectl -n "$NS" get secret db-credentials >/dev/null 2>&1; then
  [[ -f ../.env ]] && set -a && . ../.env && set +a
  kubectl -n "$NS" create secret generic db-credentials \
    --from-literal=POSTGRES_USER="${POSTGRES_USER:-postgres_admin}" \
    --from-literal=POSTGRES_PASSWORD="${POSTGRES_PASSWORD:-$(openssl rand -hex 16)}" \
    --from-literal=APP_DB_USER="${APP_DB_USER:-evaluation_app}" \
    --from-literal=APP_DB_PASSWORD="${APP_DB_PASSWORD:-$(openssl rand -hex 16)}"
fi

kubectl apply -k .

kubectl -n "$NS" rollout status statefulset/db --timeout=180s
kubectl -n "$NS" rollout status deployment/backend --timeout=300s
kubectl -n "$NS" rollout status deployment/frontend --timeout=120s
kubectl -n "$NS" get all,ingress,pvc
