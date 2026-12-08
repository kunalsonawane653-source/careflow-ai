# ADR-005: Stateless JWT (No Server Sessions)

**Status:** Accepted (Reconstructed)
**Date:** 2026-12-08
**Note:** This decision predates this record; reconstructed from code analysis during brownfield retrospective. Linked from gap-register.md G-008.

## Context

Spring Security defaults to session-based authentication. The team explicitly disabled sessions for JWT statelessness.

## Decision

Use **stateless session policy** (`SessionCreationPolicy.STATELESS`) with JWT in Authorization header.

## Configuration

```java
.sessionManagement(session -> session
    .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
```

## Rationale

| Factor | Stateless JWT | Server Sessions |
|--------|--------------|----------------|
| Scalability | ✅ Horizontal scale without session store | ❌ Requires sticky sessions or shared store |
| CSRF | ✅ Not applicable (no cookies) | ❌ CSRF protection needed |
| Complexity | ✅ Simple | ❌ Session replication, timeouts |
| Mobile/SPA | ✅ Native | ❌ Cookie issues |

## Consequences

### Positive
- True horizontal scalability
- No CSRF concerns (tokens in header, not cookies)
- Works with any client (web, mobile, CLI)

### Negative
- No server-side session invalidation (mitigated by short expiry + revocation)
- Token size in every request
- Client must securely store tokens

## Implementation

- `SessionCreationPolicy.STATELESS` in SecurityConfig
- CSRF disabled (`.csrf(csrf -> csrf.disable())`)
- Tokens in `Authorization: Bearer <token>` header
- Refresh tokens for long-lived sessions

## Related ADRs
- ADR-001: JWT over sessions
- ADR-003: Redis revocation