# syntax=docker/dockerfile:1
FROM postgres:17-alpine

# Scripts in this folder run once, the first time the data volume is initialised
COPY initdb/ /docker-entrypoint-initdb.d/

HEALTHCHECK --interval=10s --timeout=5s --start-period=20s --retries=5 \
  CMD pg_isready -U "$POSTGRES_USER" -d "$POSTGRES_DB" || exit 1
