# LoanOrchestrationBFFAPI - High Level Design

## 1. Purpose

The BFF (Backend-For-Frontend) is the single entry point for the UI. It owns authentication, request orchestration, caching, and rate limiting so those concerns do not leak into the UI or the core services.

---

## 2. Component Diagram

```
                        HTTP :8080
Browser  ------------> LoanOrchestrationBFFAPI
                              |
         +--------------------+---------------------+
         |                    |                     |
   SecurityWebFilterChain   GraphQL            LoanOps
         |                 /graphql           /api/v1/loans
   1. RateLimitFilter
   2. BlacklistTokenWebFilter
   3. NimbusReactiveJwtDecoder
   4. JwtAuthenticationConverter
         |
         v
   AuthController              LoanOperationsController
   /api/v1/auth/*             /api/v1/loans/**
         |                           |
   AuthenticationService       LoanApplicationService
         |                           |
   JwtTokenProvider            CoreLoanClient (WebClient)
         |                           |
       Redis                  LoanOriginationAPI :8081
   (blacklist + cache)
```

---

## 3. Security Filter Chain (in order)

| Step | Filter / Processor | Action |
|------|--------------------|--------|
| 1 | `RateLimitFilter` | Redis INCR/EXPIRE per client IP; returns 429 if exceeded |
| 2 | `BlacklistTokenWebFilter` | Extracts `jti` from Bearer header; rejects if found in Redis blacklist |
| 3 | `NimbusReactiveJwtDecoder` | Validates HS256 signature and `exp` claim |
| 4 | `JwtAuthenticationConverter` | Maps `role` claim to `ROLE_CUSTOMER` or `ROLE_ADMIN` GrantedAuthority |
| 5 | `@PreAuthorize` | Method-level RBAC on controller methods |

---

## 4. Caching Strategy

| Operation | Cache Key | TTL | Invalidated On |
|-----------|-----------|-----|----------------|
| GET loan application | `loan:app:{id}` | 5 min | approve / reject |
| Token blacklist | `blacklist:jti:{jti}` | Token remaining TTL | logout |

---

## 5. JWT Token Structure

```json
{
  "sub": "user-uuid",
  "email": "user@example.com",
  "name": "Jane Doe",
  "role": "CUSTOMER",
  "jti": "random-uuid",
  "type": "access",
  "iat": 1750000000,
  "exp": 1750003600
}
```

---

## 6. Key Design Decisions

| Decision | Rationale |
|----------|-----------|
| WebFlux (reactive) | Non-blocking I/O for high concurrency; better Redis + HTTP client integration |
| HS256 (symmetric) | Simple for internal use; switch to RS256 (asymmetric) for multi-service token validation |
| Redis blacklist on logout | Stateless JWT cannot be revoked without a server-side store |
| `Mono.defer()` in cache miss path | Prevents eager evaluation of fallback in `switchIfEmpty` |
| CORS via `CorsConfigurationSource` bean | `WebFluxConfigurer.addCorsMappings()` is bypassed by Spring Security filter chain |
| BFF pattern (not direct UI->API) | Hides internal service topology; single auth point; can aggregate/transform responses |
