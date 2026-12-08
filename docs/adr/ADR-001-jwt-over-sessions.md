# ADR-001: JWT Over Server-Side Sessions

**Status:** Accepted (Reconstructed)
**Date:** 2026-12-08
**Note:** This decision predates this record; reconstructed from code analysis during brownfield retrospective. Linked from gap-register.md G-008.

## Context

The CareFlow AI backend needed a stateless authentication mechanism for a REST API serving a React frontend. The team had to choose between traditional server-side sessions and JSON Web Tokens (JWT).

## Decision

Use **JWT (HS512)** for stateless authentication instead of server-side sessions.

## Rationale

| Factor | JWT | Server-Side Sessions |
|--------|-----|---------------------|
| Scalability | ✅ Stateless - no session store needed | ❌ Requires shared session store (Redis/DB) |
| Mobile/SPA Support | ✅ Native token handling | ❌ Cookie issues with CORS, mobile |
| Performance | ✅ No DB lookup per request | ❌ Session lookup on every request |
| Complexity | ✅ Simpler infrastructure | ❌ Session replication, sticky sessions |
| Security | ⚠️ Token cannot be revoked instantly | ✅ Immediate revocation possible |

Key drivers:
1. **Horizontal scaling** - Multiple backend instances without shared session store
2. **Frontend architecture** - React SPA with token in memory (not cookies)
3. **Mobile future-proofing** - JWT works natively with mobile apps
4. **Operational simplicity** - No session store to maintain/monitor

## Consequences

### Positive
- True statelessness enables easy horizontal scaling
- No session affinity/load balancer complexity
- Works seamlessly with mobile clients
- Reduced infrastructure (no Redis for sessions)

### Negative
- Tokens cannot be instantly revoked (mitigated by short expiry + Redis revocation list)
- Larger request size (tokens in Authorization header)
- Must protect against XSS (token in memory, not httpOnly cookie)

### Risks
- If JWT secret is compromised, all tokens can be forged
- No built-in token rotation for access tokens (only refresh tokens)

## Implementation Details

- **Algorithm:** HS512 (symmetric, simpler key management)
- **Access token expiry:** 24 hours (configurable via `jwt.expirationMs`)
- **Refresh token expiry:** 48 hours (configurable via `jwt.refreshExpirationMs`)
- **Revocation:** Redis-based blocklist with TTL matching token expiry
- **Secret:** Injected via `JWT_SECRET` environment variable (validated at startup)

## Related ADRs
- ADR-002: HS512 vs RS256
- ADR-003: Redis revocation vs DB
- ADR-005: Stateless JWT (no server sessions)