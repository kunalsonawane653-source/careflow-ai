# Target Design — Auth/Security Slice

## Target Shape

### Security Hardening (P0/P1)

1. **JWT Secret Validation at Startup** (G-001, P0)
   - Add `ApplicationListener<ContextRefreshedEvent>` to validate `jwt.secret` exists and meets minimum length (32 chars)
   - Fail fast with clear error if missing/weak

2. **Rate Limiting on Auth Endpoints** (G-002, P1)
   - Replace bucket4j with Spring Boot 3.2+ built-in rate limiting or Resilience4j
   - 10 req/min per IP on `/api/v1/auth/**`
   - Redis-backed for distributed deployments

3. **Input Validation on Signup** (G-003, P1)
   - Add `@Pattern`, `@Size`, `@Email` to SignupRequest fields
   - Username: alphanumeric, 3-50 chars
   - Password: min 8 chars, 1 upper, 1 lower, 1 digit, 1 special
   - Phone: E.164 format validation

4. **Account Lockout** (G-005, P1)
   - Track failed login attempts per username/IP in Redis
   - Lock after 5 failures for 15 minutes
   - Exponential backoff for repeated failures

5. **Security Headers** (G-012, P1)
   - Add HSTS (1 year), CSP, X-Frame-Options: DENY, X-Content-Type-Options: nosniff
   - Referrer-Policy: strict-origin-when-cross-origin

6. **Production CORS Config** (G-011, P1)
   - Externalize allowed origins via `cors.allowed-origins` property
   - Support comma-separated list, wildcard for dev

### Observability & Operations (P2)

7. **Structured Audit Logging** (G-007, P2)
   - Standardize AUDIT log format with correlation ID, IP, user-agent
   - Include request ID for traceability
   - Use structured logging (JSON) for SIEM integration

7. **Threat Model Documentation** (G-019, P2)
   - STRIDE analysis for auth flows
   - Document mitigations per threat

8. **Configurable Password Cost** (G-016, P2)
   - Externalize BCrypt cost via `security.bcrypt.cost` (default 12)
   - Allow override for testing (cost 4) vs production

8. **Configurable JWT Expiry** (G-018, P2)
   - Externalize `jwt.expirationMs`, `jwt.refreshExpirationMs`

8. **Configurable Token Rotation** (G-006, P2)
   - Ensure all refresh paths call rotateRefreshToken
   - Add integration test for rotation flow

### Code Quality (P1/P2)

9. **Remove TestSecurityConfig Duplication** (G-020, P2)
   - Use `@TestConfiguration` in test package
   - Or use `@Import(SecurityConfig.class)` with conditional beans

9. **Startup Secret Validation** (G-001)
   - Add `CommandLineRunner` or `ApplicationRunner` to validate secrets

9. **Password Policy Validation** (G-004)
   - Add `@Pattern` to SignupRequest.password
   - Minimum 8 chars, 1 upper, 1 lower, 1 digit, 1 special

### Documentation (P2)

10. **Retro-ADRs** (G-008)
    - ADR-001: JWT over sessions (stateless)
    - ADR-002: HS512 vs RS256 (simpler key management)
    - ADR-003: Redis revocation vs DB (performance)
    - ADR-004: BCrypt cost 12 (balance security/perf)
    - ADR-005: Stateless JWT (no server sessions)

10. **Threat Model** (G-019)
    - STRIDE analysis table per auth endpoint

11. **TestSecurityConfig Cleanup** (G-020)
    - Use `@TestConfiguration` with `@AutoConfigureMockMvc(addFilters = false)`

---

## Fix Sequence

| Phase | Tasks | Dependencies |
|-------|-------|--------------|
| 1 | G-001, G-010 (done), G-009 (done) | None |
| 2 | G-003, G-004, G-016 | G-001 |
| 3 | G-002, G-015 | Redis available |
| 3 | G-011, G-012 | SecurityConfig changes |
| 4 | G-005, G-006 | Rate limiting + Redis |
| 4 | G-007, G-019 | Audit + docs |
| 5 | G-008, G-004, G-016 | Config props |
| 6 | G-012, G-013 | Security headers, limits |
| 7 | G-008, G-019, G-020 | Docs + config cleanup |

---

## What Does NOT Change

- JWT algorithm (HS512) — adequate for symmetric secret
- BCrypt for password hashing — industry standard
- Redis for revocation — appropriate for TTL-based expiry
- Role-based access control model — sound design
- Stateless session policy — correct for JWT
- Patient auto-creation on signup — business requirement
- Audit log format — extend, don't replace