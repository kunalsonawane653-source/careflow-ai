# Threat Model — Auth/Security Slice

**Methodology:** STRIDE Analysis
**Date:** 2026-12-08
**Scope:** Authentication and security infrastructure (G-019)
**Linked from:** gap-register.md G-019

---

## System Overview

| Component | Technology | Trust Boundary |
|-----------|------------|----------------|
| Auth Controller | Spring Boot REST | External (Internet) |
| JWT Token Provider | JJWT HS512 | Internal |
| Redis | Token Revocation / Rate Limiting / Account Lockout | Internal (Trusted) |
| PostgreSQL | User/Password Storage | Internal (Trusted) |
| React Frontend | SPA | External (User Browser) |

---

## STRIDE Analysis

### 1. Spoofing (Authentication Bypass)

| Threat | Target | Likelihood | Impact | Mitigation |
|--------|--------|------------|--------|------------|
| T1.1: JWT secret compromise → forge tokens | All endpoints | Low | Critical | HS512 secret ≥256-bit, env-only, rotation invalidates all tokens |
| T1.2: Refresh token replay | `/refresh-token` | Medium | High | Rotation + Redis revocation (single-use) |
| T1.3: Weak password guess | `/signin` | High | Medium | BCrypt cost 12, account lockout (5 attempts) |
| T1.4: Username enumeration | `/signin`, `/signup` | Medium | Low | Generic error messages, rate limiting (10/min) |

### 2. Tampering (Data Integrity)

| Threat | Target | Likelihood | Impact | Mitigation |
|--------|--------|------------|--------|------------|
| T2.1: Token payload modification | All protected endpoints | Low | High | HS512 signature validation on every request |
| T2.2: Request parameter tampering | All endpoints | Medium | Medium | HTTPS enforced, input validation (@Valid) |
| T2.3: Password hash extraction | Database | Low | Critical | BCrypt one-way, no plaintext storage |

### 3. Repudiation (Audit Trail)

| Threat | Target | Likelihood | Impact | Mitigation |
|--------|--------|------------|--------|------------|
| T3.1: Actions not logged | All auth events | Medium | Medium | Structured AUDIT logging (G-007) |
| T3.2: Log tampering | Log storage | Low | High | Immutable log aggregation (external SIEM) |

### 4. Information Disclosure

| Threat | Target | Likelihood | Impact | Mitigation |
|--------|--------|------------|--------|------------|
| T4.1: Stack traces in errors | All endpoints | Low | Medium | GlobalExceptionHandler sanitizes errors |
| T4.2: Token in logs | Logging system | Low | High | Tokens never logged (only truncated prefixes) |
| T4.3: User data exposure | API responses | Low | Medium | No password/hash in responses, RBAC enforced |

### 5. Denial of Service

| Threat | Target | Likelihood | Impact | Mitigation |
|--------|--------|------------|--------|------------|
| T5.1: Auth endpoint flooding | `/signin`, `/signup` | High | High | Rate limiting 10 req/min/IP (G-002) |
| T5.2: Account lockout abuse | `/signin` | Medium | Medium | Lockout per username + IP, exponential backoff |
| T5.3: Large request upload | File upload endpoints | Low | Medium | Multipart limits 10MB (G-013) |
| T5.4: Redis exhaustion | Rate limiting / lockout | Low | High | TTL-based auto-cleanup, key expiration |

### 6. Elevation of Privilege

| Threat | Target | Likelihood | Impact | Mitigation |
|--------|--------|------------|--------|------------|
| T6.1: Role escalation via token | Protected endpoints | Low | Critical | Roles in token signed, RBAC on every endpoint |
| T6.2: Admin endpoint access | `/patients/**`, `/billing/**` | Low | High | `@PreAuthorize` + `hasRole('ADMIN')` |
| T6.3: Privilege escalation via signup | User creation | Low | Critical | Default PATIENT role, no self-assign |

---

## Attack Surface Summary

| Entry Point | Auth Required | Rate Limited | Input Validated |
|-------------|---------------|--------------|-----------------|
| POST `/api/v1/auth/signin` | No | ✅ 10/min | ✅ LoginRequest |
| POST `/api/v1/auth/signup` | No | ✅ 10/min | ✅ SignupRequest |
| POST `/api/v1/auth/refresh-token` | No | ✅ 10/min | Basic string |
| POST `/api/v1/auth/signout` | Yes | No | N/A |
| GET `/api/v1/auth/me` | Yes | No | N/A |

---

## Residual Risks

| Risk | Severity | Acceptance |
|------|----------|------------|
| Redis restart loses revocation (G-017) | Medium | Accepted - 48h max window |
| No persistent audit log storage | Medium | Accepted - stdout logs, external SIEM needed |
| HS512 secret shared across instances | Medium | Mitigated - single service ownership |
| No MFA support | Low | Future enhancement |

---

## Security Testing Coverage

| Test Type | Coverage |
|-----------|----------|
| Unit Tests | 17 tests (AuthController, services) |
| Rate Limiting | Manual / Integration needed |
| Account Lockout | 3 unit tests |
| Token Rotation | 3 unit tests |
| Input Validation | SignupRequest @Valid tests |

---

## Related Gaps

- G-002: Rate limiting implemented ✅
- G-005: Account lockout implemented ✅
- G-006: Token rotation audited ✅
- G-007: Structured audit logging ✅
- G-013: Request size limits ✅
- G-016: Configurable BCrypt cost ✅
- G-017: Token blacklist persistence documented ✅
- G-018: Configurable JWT expiry ✅
- G-020: TestSecurityConfig cleanup ✅