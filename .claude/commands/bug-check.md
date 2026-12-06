# Bug Check

## Step 1: Automated Tests (mandatory, cannot skip)

Run these commands FIRST before any code review:

```bash
# Frontend tests
cd frontend && npm run test -- --run

# Backend tests (requires JDK 21)
cd backend && mvn test
```

- If tests fail → report as highest priority bug
- If build fails → report type errors as highest priority
- Only proceed to Step 2 if both pass

## Step 2: Code Review (AI review)

Check these known AI blind spots:

1. **Sandbox / production path consistency** — Do mocked repos in tests match real repo behavior?
2. **API response shape matches frontend expectations** — Run `npm run typecheck` and verify DTOs
3. **SELECT clause completeness** — New columns added to SELECT in queries?
3. **Error handling with rollback** — Does error state clear stale data?
4. **Optimistic update race conditions** — Is state restored on API failure?
5. **Auth token lifecycle** — Refresh token rotation, revocation, /me endpoint
6. **Billing patient-invoice ownership** — Cross-user billing prevented?
7. **RBAC rules** — SecurityConfig matches controller @PreAuthorize

## Step 3: For each bug fixed, write a regression test

Follow the "Test Where Bugs Were Found" strategy:

| Bug Found In | Test To Write |
|---|---|
| `/api/v1/auth/refresh-token` | `AuthControllerTest.java` — rotation + revocation |
| `/api/v1/auth/me` | `AuthControllerTest.java` — current user retrieval |
| `/api/v1/billing/payments` | `BillingControllerTest.java` — patient-invoice ownership |
| `JwtTokenProvider.revokeRefreshToken` | `JwtTokenProviderTest.java` — revocation/rotation |
| `JwtTokenProvider.rotateRefreshToken` | `JwtTokenProviderTest.java` — old revoked, new issued |

## Quick Commands

```bash
# Full bug check (run all)
cd frontend && npm run test -- --run && cd ../backend && mvn test

# Frontend only
cd frontend && npm run test -- --run

# Backend only (needs JDK 21)
cd backend && mvn test

# Type check frontend
cd frontend && npx tsc --noEmit

# Lint frontend
cd frontend && npm run lint

# Build frontend
cd frontend && npm run build
```

## CI Integration

This check runs automatically on:
- Every push to `main`/`develop` (`.github/workflows/backend-ci.yml`, `frontend-ci.yml`)
- Every pull request

## Regression Test Template

When adding a new regression test:

```java
@Test
void bugDescription_REGRESSION_TEST_NAME() {
    // BUG-XXXX: Brief description of the bug that was fixed
    // Test verifies the exact scenario that previously failed
    
    // Arrange: Set up the exact conditions that triggered the bug
    
    // Act: Execute the code path that was broken
    
    // Assert: Verify the fix works and regression is prevented
}
```

Name tests after the bug they prevent (e.g., `refreshTokenRotation_REVOKED_OLD_TOKEN`).