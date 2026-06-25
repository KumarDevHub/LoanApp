# LoanOriginationApp - High Level Design

## 1. Purpose

Customer-facing single-page application. Handles authentication, session management, and loan application submission/listing. Built as a pnpm monorepo so auth and shared types can eventually be reused in a mobile app (Capacitor).

---

## 2. Monorepo Structure

```
LoanOriginationApp/
+-- packages/
|   +-- shared/         @loan-app/shared
|   |   +-- src/types/
|   |   |   +-- api.ts          ApiResponse<T>, LoginResponse, UserInfo
|   |   |   +-- loan.ts         LoanApplicationDTO, NewLoanApplicationRequest
|   |   +-- src/utils/
|   |       +-- errors.ts       friendlyError() -- translates raw fetch errors
|   |
|   +-- auth/           @loan-app/auth
|   |   +-- src/
|   |       +-- store.ts        Pinia store: login(), logout(), refreshAccessToken()
|   |       +-- interceptor.ts  $fetch interceptor: auto-attach + auto-refresh JWT
|   |       +-- storage.ts      Web / Capacitor storage adapters
|   |
|   +-- web/            @loan-app/web  (Nuxt 3 app)
|       +-- src/
|           +-- pages/
|           |   +-- login.vue           Login form
|           |   +-- applications.vue    Data grid + new-application modal
|           +-- composables/
|               +-- useApplications.ts  fetchApplications(), submitApplication()
```

---

## 3. Authentication Flow

```
login.vue
  |-- authStore.login({ email, password })
        |
        |-- $fetch POST /api/v1/auth/login
              |-- BFF validates credentials
              |-- Returns ApiResponse<LoginResponse>
        |
        |-- Unwrap .data -> store accessToken + user in Pinia
        |
        |-- Navigate to /applications
```

On every subsequent request, the ofetch interceptor:

```
1. Reads accessToken from Pinia store
2. Attaches Authorization: Bearer <token>
3. If response is 401:
     --> calls POST /api/v1/auth/refresh
     --> updates token in store
     --> retries original request
4. If refresh also fails:
     --> calls authStore.logout()
     --> redirects to /login
```

---

## 4. Applications Page Flow

```
applications.vue mounted
  |-- useApplications.fetchApplications()
        |-- GET /api/v1/loans/applications  (via interceptor with Bearer)
        |-- BFF proxies to Core API
        |-- Returns ApiResponse<LoanApplicationDTO[]>
        |-- Renders data grid with status filter tabs

New Application button clicked
  |-- Opens 2-step modal
      Step 1: Personal info (name, DOB, address, employment, income)
      Step 2: Loan details (amount, tier, purpose)
  |-- Submit
        |-- useApplications.submitApplication(payload)
              |-- POST /api/v1/loans/applications
              |-- BFF validates JWT -> proxies to Core API -> Core API saves + publishes to Kafka
              |-- Returns ApiResponse<LoanApplicationDTO>
              |-- Adds new application to grid
```

---

## 5. Error Handling Strategy

All API errors pass through `friendlyError(err)` before display:

| Raw error pattern | User message |
|-------------------|-------------|
| `Failed to fetch` / `ECONNREFUSED` | "Unable to reach the server. Please check your connection or try again later." |
| `timeout` / `ETIMEDOUT` | "The request timed out. Please try again." |
| HTTP 401 | "Your session has expired. Please log in again." |
| HTTP 403 | "You don't have permission to perform this action." |
| HTTP 429 | "Too many requests. Please wait a moment before trying again." |
| HTTP 500 | "An internal server error occurred. Please try again shortly." |
| HTTP 502/503/504 | "The server is temporarily unavailable. Please try again later." |
| ofetch prefix `[POST] "url": ` | Stripped, remainder capitalised |

---

## 6. Key Design Decisions

| Decision | Rationale |
|----------|-----------|
| pnpm monorepo | Shared types and auth logic reusable across web and future mobile (Capacitor) |
| `@loan-app/shared` for types | Single source of truth for DTO shapes -- avoids drift between packages |
| Pinia for auth state | Simple, typed, SSR-compatible state management |
| ofetch interceptor | Centralises token attachment and refresh logic -- no boilerplate in components |
| `friendlyError()` utility | Prevents raw HTTP error strings reaching users; consistent UX |
| 2-step modal form | Separates applicant identity (step 1) from loan parameters (step 2) -- reduces cognitive load |
| `metadata` map for applicant fields | Matches the flexible JSON column in LoanOriginationAPI; avoids a rigid DTO shape |
