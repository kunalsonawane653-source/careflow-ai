# Reconstructed Spec — Auth/Security Slice

## Requirements (Behavioral)

### R-001 User Sign-In
**WHEN** a client POSTs valid username/password to `/api/v1/auth/signin`
**THEN** the system:
1. Authenticates credentials via Spring Security AuthenticationManager
2. Generates JWT access token (HS512, 24h expiry) with claims: id, email, firstName, lastName, roles
3. Generates refresh token (48h expiry)
4. Returns both tokens in JWTResponse with "Bearer" type
5. Audits USER_LOGIN event with username, userId, SUCCESS

### R-002 User Sign-Up
**WHEN** a client POSTs valid signup data to `/api/v1/auth/signup`
**THEN** the system:
1. Validates username and email uniqueness
2. Creates User with BCrypt-hashed password (cost 12)
3. Assigns PATIENT role
4. Creates linked Patient profile with generated patient number
5. Returns success without tokens (user must sign in separately)
6. Audits USER_REGISTERED or USER_REGISTRATION_FAILED

### R-003 Token Refresh
**WHEN** a client POSTs valid refresh token to `/api/v1/auth/refresh-token`
**THEN** the system:
1. Validates token signature and expiry
2. Checks Redis revocation list for refresh token
3. Generates new access token + rotated refresh token
3. Revokes old refresh token in Redis
4. Returns new token pair
5. Audits TOKEN_REFRESHED or TOKEN_REFRESH_FAILED

### R-004 Sign-Out
**WHEN** authenticated client POSTs to `/api/v1/auth/signout`
**THEN** the system:
1. Revokes all refresh tokens for the user (placeholder implementation)
2. Clears SecurityContext
3. Audits USER_LOGOUT

### R-005 Current User
**WHEN** authenticated client GETs `/api/v1/auth/me`
**THEN** the system:
1. Extracts UserImpl from SecurityContext
2. Returns UserResponse with id, username, email, firstName, lastName, roles

### R-006 JWT Token Generation
**WHEN** generating access token
**THEN** the system:
1. Creates HS512-signed JWT with 24h expiry
2. Includes claims: id, email, firstName, lastName, roles (ROLE_*)
2. Uses secret from `jwt.secret` env var

### R-007 Refresh Token Generation
**WHEN** generating refresh token
**THEN** the system:
1. Creates HS512-signed JWT with 48h expiry
2. Contains only subject (username)
3. Same secret as access token

### R-008 Token Validation
**WHEN** validating any JWT
**THEN** the system:
1. Verifies HS512 signature with secret
2. Checks expiry
3. Returns true/false + audits result

### R-009 Token Revocation
**WHEN** revoking token
**THEN** the system:
1. SHA-256 hashes token
2. Stores in Redis with TTL matching token expiry
4. Key format: `revoked:token:<hash>` or `revoked:refresh:<hash>`

### R-010 Token Rotation
**WHEN** refreshing token
**THEN** the system:
1. Validates old refresh token
2. Revokes old refresh token in Redis
3. Generates new refresh token
4. Returns new token pair

### R-011 Role-Based Access Control
**WHEN** accessing protected endpoints
**THEN** the system enforces:
- `/api/v1/auth/**` → permitAll
- `/api/v1/patients/me` → hasRole("PATIENT")
- `/api/v1/patients/**` → hasRole("ADMIN")
- `/api/v1/appointments/**` → hasAnyRole("ADMIN","DOCTOR","PATIENT","RECEPTIONIST")
- `/api/v1/billing/**` → hasAnyRole("ADMIN","RECEPTIONIST")
- `/api/v1/doctors/**` → hasAnyRole("ADMIN","DOCTOR","RECEPTIONIST","PATIENT")
- `/health`, `/v3/api-docs/**`, `/swagger-ui/**` → permitAll
- All others → authenticated

### R-012 Password Hashing
**WHEN** creating/updating user password
**THEN** the system uses BCrypt with cost factor 12

### R-013 Audit Logging
**WHEN** security events occur
**THEN** the system logs structured AUDIT entries with:
- timestamp, event type, username/userId, result, reason (for failures)

---

## Invariants

### I-001 Token Uniqueness
No two valid tokens for the same user should have the same hash in Redis revocation store simultaneously (rotation prevents this).

### I-002 Refresh Token Single-Use
Each refresh token can only be used once; rotation invalidates the old token.

### I-003 Password Never Exposed
Password hash never returned in any API response; only stored as BCrypt hash.

### I-003a JWT Secret Never Logged
Secret key never appears in logs, only used for signing/verification.

### I-004 Role Prefix Consistency
All roles in JWT claims prefixed with "ROLE_" (Spring Security convention).

### I-005 Audit Completeness
Every auth endpoint writes exactly one AUDIT log entry.

### I-006 Token Expiry Ordering
Refresh token expiry (48h) > Access token expiry (24h) to allow refresh before access expires.

### I-007 Revocation TTL Matching
Redis revocation TTL equals token expiry to prevent unbounded growth.

### I-008 CORS Restriction
Only configured origins allowed; credentials supported.

### I-009 CSRF Disabled
Stateless JWT API uses Authorization header, not cookies → CSRF disabled.

### I-010 Session Stateless
No server-side session; STATELESS policy enforced.