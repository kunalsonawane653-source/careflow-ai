# ADR-004: BCrypt Cost Factor 12

**Status:** Accepted (Reconstructed)
**Date:** 2026-12-08
**Note:** This decision predates this record; reconstructed from code analysis during brownfield retrospective. Linked from gap-register.md G-008 and G-016.

## Context

Password hashing algorithm and cost factor needed to be chosen for user authentication.

## Decision

Use **BCrypt with cost factor 12** for password hashing.

## Rationale

| Cost Factor | Hash Time (approx) | Security Level | Use Case |
|-------------|-------------------|----------------|----------|
| 10 | ~100ms | Good | Low-risk applications |
| **12** | **~400ms** | **Strong** | **Production systems (chosen)** |
| 14 | ~1.6s | Very Strong | High-security requirements |
| 4 | ~6ms | Weak | Testing only |

## Decision Factors

1. **OWASP recommendation** - Minimum cost 12 for production as of 2023
2. **Balance security/performance** - 400ms is acceptable for login (infrequent operation)
3. **Future-proofing** - Cost 12 resists GPU-based attacks for years
4. **Configurable** - Can be overridden via `security.bcrypt.cost` property (G-016)

## Consequences

### Positive
- Strong protection against offline brute-force
- Industry standard, well-audited
- Configurable for testing (cost 4) vs production (cost 12)

### Negative
- Login latency ~400ms (acceptable for auth)
- Higher CPU during authentication spikes
- Not configurable without code change (G-016 addresses this)

## Implementation

```java
@Bean
public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder(12); // Configurable via security.bcrypt.cost
}
```

## Related ADRs
- ADR-002: HS512 vs RS256
- G-016: Configurable BCrypt cost