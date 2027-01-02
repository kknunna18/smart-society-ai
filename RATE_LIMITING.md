# Redis-backed request protection

The API uses Redis-backed fixed-window counters so all application replicas share the same request limits.

## Default policy

| Scope | Limit | Window | Temporary block |
| --- | ---: | ---: | ---: |
| Client IP on /api/ai/** | 20 requests | 60 seconds | 15 minutes after exceeding |
| Authenticated principal on /api/ai/** | 10 requests | 60 seconds | 15 minutes after exceeding |
| Client IP on /api/auth/login | 5 attempts | 15 minutes | 15 minutes after exceeding |

The login limit is an IP-level throttle; it does not replace account lockout or credential protections. A 429 response includes Retry-After. If Redis is unavailable, protected endpoints fail closed with 503 rather than forwarding unmetered requests to paid AI services.

## Environment variables

- RATE_LIMIT_ENABLED (default true)
- RATE_LIMIT_IP_REQUESTS (default 20)
- RATE_LIMIT_IP_WINDOW_SECONDS (default 60)
- RATE_LIMIT_USER_REQUESTS (default 10)
- RATE_LIMIT_USER_WINDOW_SECONDS (default 60)
- RATE_LIMIT_BLOCK_SECONDS (default 900)
- RATE_LIMIT_LOGIN_IP_REQUESTS (default 5)
- RATE_LIMIT_LOGIN_WINDOW_SECONDS (default 900)
- REDIS_HOST (default localhost)
- REDIS_PORT (default 6379)
- REDIS_PASSWORD (optional)

## Deployment and proxy security

The application uses the servlet container's resolved remote address. `server.forward-headers-strategy=framework` enables forwarded-header support for reverse-proxy deployments. Only enable this when the application is reachable exclusively through a trusted reverse proxy (such as Caddy) that overwrites client-supplied forwarding headers. Do not expose the application port publicly or trust arbitrary X-Forwarded-For values; otherwise clients can spoof their IP and evade IP limits.

For production, run Redis on a private network, enable Redis authentication/TLS where supported, persist data as appropriate, and do not publish the Redis port to the public internet. The included Compose Redis service is intended for local development.

## Scope

Limits currently protect AI chat, Realtime voice session/tool/transcript/usage endpoints, and login. The user key uses the authenticated Spring Security principal name. IP and principal identifiers are SHA-256 hashed before being used as Redis keys; raw IP addresses and usernames are not stored in counter keys.

These are starting defaults. Tune them using observed legitimate traffic and monitor 429/503 rates before increasing limits.
