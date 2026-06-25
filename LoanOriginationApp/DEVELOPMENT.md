# Loan Origination Frontend - Development Guide

## Architecture Overview

This is a monorepo using **pnpm workspaces** with three main packages:

### 1. `@loan-app/web` (Nuxt 3 SPA)

The main user interface supporting both web and mobile (via Capacitor).

**Key Features:**

- File-based routing (Vue Router)
- SSR disabled (SPA only) for faster builds
- Pinia for state management
- TypeScript for type safety
- Automatic token injection in HTTP requests

**Structure:**

```
src/
├── pages/         # Routes (pages/*.vue → /route-name)
├── layouts/       # Layout templates (default, dashboard)
├── components/    # Reusable Vue components
├── composables/   # Vue 3 composition functions
├── middleware/    # Route guards
└── assets/        # CSS, images, fonts
```

### 2. `@loan-app/shared` (Shared Types)

TypeScript interfaces and utility types shared across packages.

**Contents:**

- `types/loan.ts` - Loan DTOs (LoanTermsDTO, ProductDTO, etc.)
- `types/api.ts` - API request/response types
- `utils/` - Common helper functions

### 3. `@loan-app/auth` (JWT Authentication)

Handles all authentication logic including JWT decode, storage, and Pinia store.

**Contents:**

- `jwt.ts` - JWT decode, expiration checks
- `storage.ts` - Storage adapters (web/mobile)
- `interceptor.ts` - HTTP interceptor for token injection
- `store.ts` - Pinia auth store

---

## Authentication Flow

### 1. User Login

```typescript
// pages/login.vue
const handleLogin = async () => {
  const { email, password } = formData;

  const response = await $fetch("/auth/login", {
    method: "POST",
    body: { email, password },
  });

  // Backend returns:
  // { accessToken: "jwt-token", refreshToken: "refresh-jwt" }
};
```

### 2. Token Storage

**Web:**

- Access Token: Stored in Pinia store (memory)
- Refresh Token: HTTP-only cookie (set by server)

**Mobile (Capacitor):**

- Both tokens: Stored in native secure storage via `@capacitor/preferences`

### 3. Request Interceptor

Every API call automatically includes the JWT:

```typescript
// composables/useApi.ts
const api = $fetch.create({
  baseURL: config.public.apiBase,
  onRequest: ({ options }) => {
    const token = authStore.getToken();
    options.headers.Authorization = `Bearer ${token}`;
  },
});
```

### 4. Token Refresh

When access token expires:

```typescript
// auth/store.ts - Pinia store
const refreshAccessToken = async () => {
  const response = await $fetch("/auth/refresh", {
    method: "POST",
    body: { refreshToken: store.refreshToken },
  });

  // Store new tokens
  store.accessToken = response.accessToken;
};
```

---

## Redis Integration (Backend)

The BFF uses Redis for two critical patterns:

### Pattern 1: API Response Caching

```
User Request → Check Redis Cache
                ├─ Hit: Return cached data
                └─ Miss: Fetch from Core Service → Store in Redis
```

**Cache Key Structure:**

```
terms::tier-1                    (Static configuration)
products::page-1                 (Paginated data)
user-profile::userId             (User-specific data)
```

**TTL Strategy:**

- Static data: 2 hours
- User-specific: 15 minutes
- Frequently accessed: 5 minutes

### Pattern 2: Token Blacklist (Logout)

```
POST /auth/logout
├─ Extract JWT signature (JTI)
├─ Push to Redis SET: "blacklist::jti-signature"
│  TTL = token expiration time
├─ On every request: Check if token JTI is in blacklist

Logout Flow:
1. Client calls logout endpoint
2. Backend adds token signature to Redis blacklist
3. Client clears local tokens
4. Any subsequent API calls with that token are rejected
```

---

## Building Features

### Adding a New Page

1. Create page file in `src/pages/`:

```typescript
// src/pages/loans.vue
<script setup lang="ts">
definePageMeta({
  layout: 'dashboard',
  middleware: 'auth'  // Requires authentication
})
</script>

<template>
  <div>Loan page content</div>
</template>
```

2. Page automatically routes to `/loans`

### Adding a Composable

1. Create in `src/composables/useFeatureName.ts`:

```typescript
export const useLoans = () => {
  const api = useApi();
  const loading = ref(false);

  const fetchLoans = async () => {
    loading.value = true;
    return await api("/loans");
  };

  return { loading, fetchLoans };
};
```

2. Use in component:

```typescript
<script setup>
const { loading, fetchLoans } = useLoans()
</script>
```

### Adding a GraphQL Query

1. Create composable:

```typescript
export const useGraphQL = () => {
  const config = useRuntimeConfig();

  return $fetch.create({
    baseURL: `${config.public.apiBase}/graphql`,
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Authorization: () => `Bearer ${authStore.getToken()}`,
    },
  });
};
```

2. Execute query:

```typescript
const gql = useGraphQL();

const query = `
  query GetLoans {
    loans {
      id
      amount
      status
    }
  }
`;

const result = await gql({ query });
```

---

## Middleware & Route Protection

### Auth Middleware

Located at `src/middleware/auth.ts`:

```typescript
export default defineRouteMiddleware(async (to) => {
  const authStore = useAuthStore();

  // Public routes (no auth required)
  if (["/login", "/register"].includes(to.path)) {
    return;
  }

  // Protected routes
  if (!authStore.isAuthenticated) {
    return navigateTo("/login");
  }
});
```

### Apply to Routes

```typescript
definePageMeta({
  middleware: "auth", // Requires authentication
});
```

---

## Environment Configuration

### Development (.env.local)

```env
NUXT_PUBLIC_API_BASE=http://localhost:8080/api/v1
NUXT_PUBLIC_JWT_ISSUER=api.example.com
```

### Production (.env.production)

```env
NUXT_PUBLIC_API_BASE=https://api.example.com/api/v1
NUXT_PUBLIC_JWT_ISSUER=api.example.com
```

---

## Error Handling

### Global Error Handler

Nuxt automatically catches errors in `server/routes/api/_catch.ts`

### Per-Request Error Handling

```typescript
const handleApiError = async (error: any) => {
  if (error.status === 401) {
    // Token expired or invalid
    await authStore.logout();
    navigateTo("/login");
  } else if (error.status === 403) {
    // Forbidden
    console.warn("Access denied");
  } else if (error.status === 500) {
    // Server error
    console.error("Server error", error);
  }
};
```

---

## Performance Optimization

### Code Splitting

Nuxt automatically code-splits pages:

```
/dashboard    → dashboard.chunk.js
/products     → products.chunk.js
/loans        → loans.chunk.js
```

### Component Lazy Loading

```typescript
<script setup>
const ProductsTable = defineAsyncComponent(
  () => import('~/components/ProductsTable.vue')
)
</script>
```

### Asset Optimization

- Images: Automatically optimized in `public/` folder
- CSS: Scoped styles, automatic purging
- TypeScript: Stripped at build time

---

## Testing Strategy

### Unit Tests

```typescript
// composables/__tests__/useApi.test.ts
import { vi } from "vitest";
import { useApi } from "../useApi";

describe("useApi", () => {
  it("should include auth header", async () => {
    const api = useApi();
    // Mock test here
  });
});
```

### E2E Tests

```typescript
// e2e/login.spec.ts
import { test, expect } from "@playwright/test";

test("login flow", async ({ page }) => {
  await page.goto("http://localhost:3000/login");
  await page.fill("input[type=email]", "test@example.com");
  await page.click("button[type=submit]");
  await expect(page).toHaveURL("/dashboard");
});
```

---

## Deployment

### Production Build

```bash
# Builds all packages
pnpm build

# Output in packages/web/.output/
```

### Deploy Targets

- **Vercel/Netlify**: Auto-deploys from Git
- **Docker**: Build Docker image from .output
- **Static Hosting**: Deploy .output/public to S3/CDN

### Docker Example

```dockerfile
FROM node:18-alpine

WORKDIR /app
COPY .output .

EXPOSE 3000
CMD ["node", "server/index.mjs"]
```

---

## Debugging

### DevTools

1. Open browser DevTools (F12)
2. Install Vue DevTools extension
3. View component tree, state, events

### Nuxt Devtools

```typescript
// nuxt.config.ts
export default defineNuxtConfig({
  devtools: { enabled: true },
});
```

Access at `/__nuxt_devtools/`

---

## Common Issues & Solutions

| Issue                                   | Solution                          |
| --------------------------------------- | --------------------------------- |
| "Cannot find module '@loan-app/shared'" | Run `pnpm install` in root        |
| Port 3000 in use                        | `pnpm dev -- -p 3001`             |
| Stale cache                             | `rm -rf .nuxt && pnpm dev`        |
| Auth not persisting                     | Check localStorage/SessionStorage |
| CORS errors                             | Configure CORS in backend         |
| Token not injecting                     | Check Pinia store for token value |

---

## Next Steps

1. **Connect Backend API**: Update `.env.local` with real API URL
2. **Implement Loan Pages**: Build loan list, detail, create forms
3. **Add GraphQL Client**: Implement GraphQL queries
4. **Mobile Build**: Run Capacitor build for iOS/Android
5. **Add Tests**: Implement Vitest and Playwright tests
6. **Configure CI/CD**: GitHub Actions for automated testing

---

## Resources

- [Nuxt 3 Docs](https://nuxt.com)
- [Vue 3 Guide](https://vuejs.org)
- [Pinia Store](https://pinia.vuejs.org)
- [Capacitor Docs](https://capacitorjs.com)
- [JWT Handbook](https://auth0.com/resources/ebooks/jwt-handbook)
