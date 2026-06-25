# ─────────────────────────────────────────────────────────────────────────────
# Stage 1 — Install & Build
#   pnpm is enabled via corepack (ships with Node 22).
#   Workspace package.json files are copied before source so that
#   `pnpm install` is cached and only re-runs when dependencies change.
# ─────────────────────────────────────────────────────────────────────────────
FROM node:22-alpine AS builder

WORKDIR /app

# Enable pnpm through corepack (avoids a separate npm install step)
RUN corepack enable && corepack prepare pnpm@9 --activate

# ── Copy workspace manifests (dependency cache layer) ──────────────────────
COPY package.json          package.json
COPY pnpm-lock.yaml        pnpm-lock.yaml
COPY pnpm-workspace.yaml   pnpm-workspace.yaml
COPY .npmrc                .npmrc

# Stub package.json for each workspace package so pnpm can resolve the graph
COPY packages/shared/package.json  packages/shared/package.json
COPY packages/auth/package.json    packages/auth/package.json
COPY packages/web/package.json     packages/web/package.json

# Install all workspace dependencies (frozen lockfile for reproducibility)
RUN pnpm install --frozen-lockfile

# ── Copy source and build ──────────────────────────────────────────────────
COPY packages/ packages/

# Build outputs → packages/web/.output/
RUN pnpm build


# ─────────────────────────────────────────────────────────────────────────────
# Stage 2 — Runtime
#   Only the compiled Nuxt output is included; no source, node_modules, or
#   build tooling.  Runs as a non-root user.
#
#   Nuxt 3 server output (node .output/server/index.mjs) is a self-contained
#   Node server; it reads NUXT_PUBLIC_* env vars at startup so the image
#   works across environments without rebuilding.
# ─────────────────────────────────────────────────────────────────────────────
FROM node:22-alpine AS runtime

WORKDIR /app

RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# Copy only the compiled server output from the builder stage
COPY --from=builder /app/packages/web/.output ./

RUN chown -R appuser:appgroup /app

USER appuser

EXPOSE 3000

ENV NODE_ENV=production
ENV HOST=0.0.0.0
ENV PORT=3000

# NUXT_PUBLIC_API_BASE must be provided at runtime, e.g.:
#   docker run -e NUXT_PUBLIC_API_BASE=http://localhost:8080/api/v1 ...
CMD ["node", "server/index.mjs"]
