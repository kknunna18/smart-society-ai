# Backend container deployment

## Build

```bash
docker build -t smart-society-ai:local .
```

## Run

Supply secrets through your deployment platform or a protected environment file. Do not commit real credentials.

```bash
docker run -d --name smart-society-ai \
  -p 8080:8080 \
  -e SERVER_PORT=8080 \
  -e DB_URL="$DB_URL" \
  -e DB_USERNAME="$DB_USERNAME" \
  -e DB_PASSWORD="$DB_PASSWORD" \
  -e OPENAI_API_KEY="$OPENAI_API_KEY" \
  -e JWT_SECRET="$JWT_SECRET" \
  -e JWT_EXPIRATION_MS="$JWT_EXPIRATION_MS" \
  -e MCP_SERVER_URL="http://<mcp-service-host>:8081" \
  smart-society-ai:local
```

The database URL should use the managed PostgreSQL provider's SSL connection settings. Keep PostgreSQL private and do not publish port 5432 on the VM.

The image runs as an unprivileged user and listens on port 8080. The application exposes Spring Boot Actuator health at `/actuator/health`; restrict management endpoints as appropriate for the environment.
