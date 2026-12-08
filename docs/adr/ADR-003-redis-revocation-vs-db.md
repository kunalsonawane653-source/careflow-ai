# ADR-003: Redis Revocation List vs Database

**Status:** Accepted (Reconstructed)
**Date:** 2026-12-08
**Note:** This decision predates this record; reconstructed from code analysis during brownfield retrospective. Linked from gap-register.md G-008.

## Context

With stateless JWT (ADR-001), token revocation requires a blocklist. The team needed to choose between Redis and PostgreSQL for storing revoked tokens.

## Decision

Use **Redis** for token revocation blocklist with TTL-based expiration.

## Rationale

| Factor | Redis | PostgreSQL |
|--------|-------|------------|
| Read Latency | ~sub-ms | ~1-5ms |
| Write Latency | ~sub-ms | ~1-5ms |
| TTL Support | Native (`EXPIRE`) | Manual cleanup job needed |
| Memory Efficiency | Optimized for ephemeral data | Row overhead |
| Operations | Simpler for cache-like data | ACID, but overkill for TTL data |
| Cost | In-memory (higher per GB) | Disk-based (cheaper per GB) |

## Decision Factors

1. **TTL is native** - Redis `EXPIRE` automatically cleans up revoked entries when tokens expire
2. **Performance critical** - Token validation happens on EVERY request; sub-ms latency matters
3. **Data is ephemeral** - Revocation entries only live as long as token TTL (max 48h)
4. **Already using Redis** - Infrastructure exists for rate limiting (G-002) and account lockout (G-005)

## Consequences

### Positive
- Automatic cleanup via TTL (no cleanup jobs)
- Sub-millisecond revocation checks
- Redis already in stack

### Negative
- **Revocation lost on Redis restart** - Tokens issued before restart remain valid until expiry
- Memory usage grows with active revoked tokens (mitigated by short TTL)
- Additional infrastructure dependency

## Known Limitation (G-017)

Token blacklist is **not persisted across Redis restarts**. This is an accepted trade-off:
- Maximum exposure: tokens issued in last 48h (refresh token TTL)
- Mitigation: Short token expiry limits window
- Future: Could persist to DB on revocation if compliance requires

## Implementation Details

- Key format: `revoked:token:<SHA256>` and `revoked:refresh:<SHA256>`
- TTL: Matches token expiry (24h for access, 48h for refresh)
- Hash: SHA-256 of token (not stored in plaintext)

## Related ADRs
- ADR-001: JWT over sessions
- ADR-005: Stateless JWT
- G-017: Token blacklist persistence