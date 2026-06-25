# LoanOriginationApp

Frontend for the Loan Origination platform.
Built with **Nuxt 3 / Vue 3** as a **pnpm monorepo**.

---

## Monorepo Structure

```
LoanOriginationApp/
+-- packages/
|   +-- shared/      @loan-app/shared  -- types, error utils (LoanApplicationDTO, friendlyError, etc.)
|   +-- auth/        @loan-app/auth    -- Pinia auth store, JWT interceptor, storage adapters
|   +-- web/         @loan-app/web     -- Nuxt 3 app (pages, components, composables)
+-- package.json          (workspace root)
+-- pnpm-workspace.yaml
+-- pnpm-lock.yaml
```

---

## Tech Stack

| Component | Technology |
|-----------|-----------|
| Framework | Nuxt 3, Vue 3 |
| State | Pinia |
| HTTP | ofetch ($fetch) with JWT interceptor |
| Package manager | pnpm 9 (monorepo workspaces) |
| Build | Vite (via Nuxt) |
| Node | 22 |

---

## Running Locally

**Prerequisites:** Node 22+, pnpm 9+

```bash
# Install all workspace dependencies
pnpm install

# Start dev server (hot reload)
pnpm dev

# Or run from the web package directly
cd packages/web && pnpm dev
```

App available at: http://localhost:3000

The API base URL defaults to `http://localhost:8080/api/v1`.
Override via environment variable:

```bash
NUXT_PUBLIC_API_BASE=http://my-bff:8080/api/v1 pnpm dev
```

---

## Pages

| Path | Description |
|------|-------------|
| `/login` | Login form - authenticates via BFF JWT |
| `/applications` | Data grid of loan applications + new application modal (2-step form) |

---

## Key Packages

### `@loan-app/shared`

- `LoanApplicationDTO` - canonical loan application type
- `ApiResponse<T>` - BFF response envelope
- `friendlyError(err)` - translates raw fetch errors into user-friendly messages

### `@loan-app/auth`

- `useAuthStore()` - login, logout, refreshAccessToken, token storage
- `createAuthInterceptor()` - ofetch interceptor that attaches Bearer tokens and auto-refreshes on 401

---

## Building for Production

```bash
pnpm build
# Output: packages/web/.output/
node packages/web/.output/server/index.mjs
```

---

## Building the Docker Image

```bash
docker build -t loan-ui:latest .
```

The image uses a multi-stage build:
1. `node:22-alpine` builder - installs dependencies and runs `pnpm build`
2. `node:22-alpine` runtime - serves only the compiled `.output/` directory as non-root user
