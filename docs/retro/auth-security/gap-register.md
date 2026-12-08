# Gap Register — Auth/Security Slice

## Perimeter
**Scope**: Backend authentication and security infrastructure
**Entry points**:
- `backend/src/main/java/com/careflow/controller/AuthController.java`
- `backend/src/main/java/com/careflow/security/JwtTokenProvider.java`
- `backend/src/main/java/com/careflow/config/SecurityConfig.java`
- `backend/src/main/java/com/careflow/config/TestSecurityConfig.java`
- `backend/src/main/java/com/careflow/exception/GlobalExceptionHandler.java`
- `backend/src/main/java/com/careflow/security/CustomUserDetailsService.java`
- `backend/src/main/java/com/careflow/security/UserImpl.java`
- `backend/src/main/java/com/careflow/security/JwtAuthenticationFilter.java`
- Tests: `backend/src/test/java/com/careflow/controller/AuthControllerTest.java`
- `backend/src/test/java/com/careflow/service/impl/PatientServiceImplTest.java`
- `backend/src/test/java/com/careflow/service/impl/DoctorServiceImplTest.java`

**Callers/Blast radius**: All authenticated endpoints, all controllers, all services requiring authentication

**Current phase**: Phase 5 - Forward Execution

**Budget**: ~15 files, ~2000 lines

---

## Gap Register

| ID | Axis | Gap | Evidence | Forward fix | Severity | Effort | Status |
|----|------|-----|----------|-------------|----------|--------|--------|
| G-001 | practice | JWT secret hardcoded default in application.yml | application.yml line 56: `secret: ${JWT_SECRET}` but no validation | Add startup validation, fail fast if missing | P0 | S | done |
| G-002 | practice | No rate limiting on auth endpoints | SecurityConfig.java - bucket4j removed, no replacement | Add Spring Boot rate limiting (Redis-backed) | P1 | M | done |
| G-003 | practice | Missing input validation on signup | AuthController.java - uses @Valid but no custom constraints | Add jakarta validation annotations to SignupRequest | P1 | S | done |
| G-004 | practice | No password complexity requirements | User entity - no constraints on passwordHash | Add password policy validation | P2 | S | done |
| G-005 | practice | No account lockout after failed attempts | AuthController - no tracking of failed logins | Implement failed attempt tracking + lockout | P1 | M | done |
| G-006 | practice | Refresh token rotation not enforced on all paths | JwtTokenProvider.rotateRefreshToken() but not called everywhere | Audit all token refresh paths | P1 | S | done |
| G-007 | practice | No audit logging for security events | GlobalExceptionHandler - no audit for auth failures | Add structured audit logging | P2 | S | done |
| G-008 | thinking | No documented security architecture decisions | No ADRs for auth/security choices | Create retro-ADRs for JWT, rate limiting, password policy | P2 | S | done |
| G-009 | coding-practice | Tests use @InjectMocks without proper Spring context | AuthControllerTest uses @InjectMocks | Already fixed: simplified to plain Mockito | P1 | S | done |
| G-010 | coding-practice | auditLog uses immutable Map causing UnsupportedOperationException | AuthController.java:62, GlobalExceptionHandler | Fixed: mutable copy | P0 | S | done |
| G-011 | missing-features | No CORS configuration for production | SecurityConfig - hardcoded localhost origins | Environment-based CORS config | P1 | S | done |
| G-012 | missing-features | No security headers (HSTS, CSP, X-Frame-Options) | SecurityConfig - no headers config | Add security headers | P1 | M | done |
| G-013 | missing-features | No request size limits | No multipart/file upload limits | Add request size limits | P2 | S | done |
| G-014 | tech-selection | Lombok version 1.18.48 (older) | pom.xml - downgraded from 1.18.54 for JDK 21 | Upgrade when Spring Boot 3.3+ available | P3 | S | open |
| G-015 | tech-selection | bucket4j removed (not in Maven Central) | SecurityConfig - no rate limiting | Use Spring Boot built-in or Resilience4j | P2 | M | done |
| G-016 | practice | No password hashing cost configuration | BCryptPasswordEncoder(12) hardcoded | Make cost configurable via config | P2 | S | done |
| G-017 | practice | No token blacklist persistence across restarts | Redis-based revocation lost on restart | Document as known limitation or persist | P2 | S | done |
| G-018 | practice | JWT expiration times hardcoded | application.yml: 24h access, 48h refresh | Make configurable via env | P2 | S | done |
| G-019 | thinking | No threat model documented | No STRIDE/ATT&CK mapping for auth flows | Document threat model | P2 | S | done |
| G-020 | practice | TestSecurityConfig duplicates SecurityConfig | TestSecurityConfig.java + SecurityConfig.java | Use @TestConfiguration or shared config | P2 | S | done |