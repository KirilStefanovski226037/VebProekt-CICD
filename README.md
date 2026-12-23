# VebProekt (Dockerized)

An LLM-evaluation workspace builder: a PostgreSQL database, a Spring Boot API and a React frontend, each in its own container and orchestrated with Docker Compose.

```bash
cp .env.example .env        # then set strong passwords
docker compose up -d --build
# open http://localhost:3000
```

Kubernetes: `cd k8s && ./cluster-setup.sh && ./deploy.sh`, then open http://vebproekt.localhost:8081

CI/CD: GitHub Actions (`.github/workflows/ci-cd.yml`) tests everything and pushes the images to `ghcr.io/kirilstefanovski226037/vebproekt-{db,backend,frontend}`.

See **[DOCUMENTATION.md](DOCUMENTATION.md)** for the full write-up.

Forked from [TheeOliver/VebProekt](https://github.com/TheeOliver/VebProekt).

Elaborat (Macedonian, PDF): [docs/elaborat/elaborat.pdf](docs/elaborat/elaborat.pdf). Rebuild it from `elaborat.html` with `docs/elaborat/build-pdf.sh`.
