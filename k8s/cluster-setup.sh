#!/usr/bin/env bash
# Creates a local k3s cluster (in Docker, via k3d) with Traefik as the ingress controller.
# The ingress is reachable at http://vebproekt.localhost:8081
set -euo pipefail
CLUSTER=${CLUSTER:-vebproekt}

if ! k3d cluster list "$CLUSTER" >/dev/null 2>&1; then
  # Single node (server only): enough for a demo and the most reliable setup on Docker Desktop / WSL
  k3d cluster create "$CLUSTER" --agents 0 -p "8081:80@loadbalancer" --wait --timeout 500s
fi
kubectl config use-context "k3d-$CLUSTER"

# Optional: use locally built images instead of pulling from GHCR
#   IMPORT_LOCAL=1 ./cluster-setup.sh
if [[ "${IMPORT_LOCAL:-0}" == "1" ]]; then
  for c in db backend frontend; do
    docker tag "vebproekt-$c:latest" "ghcr.io/kirilstefanovski226037/vebproekt-$c:latest"
  done
  # Stream each image straight into the node's containerd
  # (more reliable than "k3d image import" on Docker Desktop / WSL)
  for c in db backend frontend; do
    docker save "ghcr.io/kirilstefanovski226037/vebproekt-$c:latest" \
      | docker exec -i "k3d-$CLUSTER-server-0" ctr -n k8s.io images import -
  done
fi
kubectl get nodes
