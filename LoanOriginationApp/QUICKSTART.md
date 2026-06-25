# Loan Origination Frontend - Quick Start

## Installation

```bash
# Clone the repository
# Navigate to LoanOriginationApp folder

# Install dependencies using pnpm
pnpm install
```

## Development

```bash
# Start development server
pnpm dev

# Access at http://localhost:3000
# Login page: /login
# Dashboard: /dashboard (protected)
```

## Project Structure

```
packages/
├── web/                 # Nuxt 3 SPA (Web + Mobile Capacitor)
│   ├── src/
│   │   ├── pages/      # Routes (file-based)
│   │   ├── components/ # Vue components
│   │   ├── layouts/    # Layouts (default, dashboard)
│   │   ├── composables/# Custom hooks
│   │   ├── middleware/ # Route middleware (auth)
│   │   └── app.vue     # Entry component
│   └── nuxt.config.ts  # Nuxt configuration
│
├── shared/              # Shared types & interfaces
│   └── src/
│       ├── types/      # TypeScript definitions
│       └── utils/      # Utility functions
│
└── auth/                # JWT authentication
    └── src/
        ├── jwt.ts      # JWT utilities
        ├── storage.ts  # Token storage adapters
        ├── store.ts    # Pinia auth store
        └── interceptor.ts # API interceptor
```

## Authentication & JWT

### Login Flow

1. User enters credentials on `/login` page
2. Backend Auth Service returns access and refresh tokens
3. Tokens stored securely:
   - **Web**: Access token in memory, refresh token in HttpOnly cookie
   - **Mobile**: Both tokens in Capacitor secure storage
4. Subsequent API calls include `Authorization: Bearer <token>` header

### Key Files

- `packages/auth/src/store.ts` - Pinia auth store
- `packages/web/src/middleware/auth.ts` - Route protection
- `packages/web/src/composables/useApi.ts` - API client setup

## API Integration

### Base URL

Set via environment variable:

```env
NUXT_PUBLIC_API_BASE=http://localhost:8080/api/v1
```

### Example API Call

```typescript
const { useApi } = useApi();
const products = await api<ProductDTO[]>("/products");
```

## Environment Variables

Copy `.env.example` to `.env.local`:

```bash
cp .env.example .env.local
```

Variables:

- `NUXT_PUBLIC_API_BASE` - Backend API URL
- `NUXT_PUBLIC_JWT_ISSUER` - JWT issuer identifier

## Building for Production

```bash
# Build all packages
pnpm build

# Build web specifically
pnpm web:build

# Preview build
pnpm web:preview
```

## Mobile (Capacitor) Setup

```bash
# Install Capacitor
pnpm add -D @capacitor/core @capacitor/cli

# Build web app
pnpm web:build

# Copy assets to native
npx cap copy

# Open iOS simulator
npx cap open ios

# Open Android emulator
npx cap open android
```

## Testing

```bash
# Run tests
pnpm test

# Run with UI
pnpm test:ui
```

## Linting

```bash
# Lint entire monorepo
pnpm lint

# Lint web package
pnpm web:lint
```

## Key Features

✅ **Monorepo** - pnpm workspaces for shared code
✅ **JWT Auth** - Secure token-based authentication
✅ **Responsive** - Works on web and mobile (Capacitor)
✅ **RTL Ready** - Support for right-to-left languages
✅ **TypeScript** - Full type safety
✅ **Pinia State** - Centralized auth state management
✅ **Redis Support** - Backend caching ready
✅ **GraphQL Ready** - API clients for REST and GraphQL

## Default Credentials (Development)

⚠️ Use these only for testing:

- Email: `demo@example.com`
- Password: `password123`

## Troubleshooting

**Port already in use:**

```bash
pnpm dev -- -p 3001
```

**Dependencies not installing:**

```bash
rm -rf node_modules pnpm-lock.yaml
pnpm install
```

**Capacitor build issues:**

```bash
npx cap sync
npx cap update
```

## Resources

- [Nuxt Documentation](https://nuxt.com)
- [Vue 3 Guide](https://vuejs.org)
- [Pinia State Management](https://pinia.vuejs.org)
- [Capacitor iOS/Android](https://capacitorjs.com)
- [JWT Best Practices](https://tools.ietf.org/html/rfc7519)

## Support

For issues or questions, contact the development team.
