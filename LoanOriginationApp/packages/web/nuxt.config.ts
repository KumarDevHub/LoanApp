export default defineNuxtConfig({
  srcDir: "src/",
  compatibilityDate: "2026-06-25",
  devtools: { enabled: true },
  app: {
    head: {
      title: "Loan Origination Application",
      meta: [
        { charset: "utf-8" },
        { name: "viewport", content: "width=device-width, initial-scale=1" },
        {
          name: "description",
          content: "Loan Origination Application - Web & Mobile",
        },
      ],
    },
  },
  modules: ["@pinia/nuxt"],
  runtimeConfig: {
    public: {
      apiBase:
        process.env.NUXT_PUBLIC_API_BASE || "http://localhost:8080/api/v1",
      jwtAlg: "RS256",
      jwtIssuer: process.env.NUXT_PUBLIC_JWT_ISSUER || "api.example.com",
    },
  },
  nitro: {
    prerender: {
      crawlLinks: false,
      routes: ["/sitemap.xml"],
    },
  },
  typescript: {
    strict: true,
    tsConfig: {
      compilerOptions: {
        baseUrl: ".",
        paths: {
          "@/*": ["./<dir>/*"],
          "@loan-app/shared": ["../shared/src"],
          "@loan-app/auth": ["../auth/src"],
        },
      },
    },
  },
});
