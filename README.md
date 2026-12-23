# VebProekt (Dockerized)

An LLM-evaluation workspace builder: a PostgreSQL database, a Spring Boot API and a React frontend, each in its own container and orchestrated with Docker Compose.

```bash
cp .env.example .env        # then set strong passwords
docker compose up -d --build
# open http://localhost:3000
```

See **[DOCUMENTATION.md](DOCUMENTATION.md)** for the full write-up: project overview, technologies, architecture, the security fixes, how each component was dockerized, and the Compose setup.

Forked from [TheeOliver/VebProekt](https://github.com/TheeOliver/VebProekt).
