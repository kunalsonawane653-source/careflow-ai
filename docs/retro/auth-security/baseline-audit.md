# Baseline Audit — Auth/Security Slice

## Manifest & Framework Fingerprint
- **Framework**: Spring Boot 3.2.0, Spring Security 6.2
- **Language**: Java 21 (Temurin)
- **Build**: Maven 3.9+
- **Security Stack**: JWT (jjwt 0.11.5), BCrypt, Redis (Lettuce), Spring Security
- **Testing**: JUnit 5, Mockito, Spring MVC Test, @WebMvcTest

## Entry Points
| Endpoint | Method | Auth | Purpose |
|----------|--------|------|---------|
| `/api/v1/auth/signin` | POST | Public | Username/password → JWT + refresh |
| `/api/v1/auth/signup` | POST | Public | Register user + patient profile |
| `/api/v1/auth/refresh-token` | POST | Refresh token | Rotate access + refresh tokens |
| `/api/v1/auth/signout` | POST | Access token | Revoke tokens, clear context |
| `/api/v1/auth/me` | GET | Access token | Current user info |

## Test Layout
| Test Class | Tests | Status |
|------------|-------|--------|
| AuthControllerTest | 4 | PASS |
| PatientServiceImplTest | 4 | PASS |
| DoctorServiceImplTest | 4 | PASS |

## CI Checks
- Backend CI: `mvn clean compile test` on JDK 21 (Temurin)
- Frontend CI: `npm test` + `npm run test:e2e`
- Docker build verification

## TODO/FIXME Inventory
| File | Line | Marker | Context |
|------|------|--------|---------|
| JwtTokenProvider.java | 153-157 | FIXME | `revokeAllRefreshTokens` - placeholder implementation |
| SecurityConfig.java | 77-79 | TODO | CORS origins hardcoded to localhost |
| AuthController.java | 153-157 | FIXME | `revokeAllRefreshTokens` placeholder |

## Current Test Results
```
Backend:  12 tests PASS (4 AuthController + 4 DoctorService + 4 PatientService)
Frontend: 34 unit tests PASS
E2E: 5 tests PASS
```

## Code Coverage
Not measured (no JaCoCo configured)

## Lint/Static Analysis
- SpotBugs: Not configured
- Checkstyle: Not configured
- Spotless: Not configured