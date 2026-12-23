# syntax=docker/dockerfile:1

# ---------- Stage 1: build the static bundle ----------
FROM node:22-alpine AS build
WORKDIR /app

# Install exact versions from the lockfile; cached until dependencies change
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund

COPY . .
RUN npm run build

# ---------- Stage 2: serve with nginx (non-root image) ----------
FROM nginxinc/nginx-unprivileged:1.29-alpine

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/build /usr/share/nginx/html

# nginx-unprivileged runs as uid 101 and listens on 8080 (no root needed for port 80)
EXPOSE 8080

HEALTHCHECK --interval=10s --timeout=3s --start-period=10s --retries=3 \
  CMD wget -qO- http://127.0.0.1:8080/healthz || exit 1
