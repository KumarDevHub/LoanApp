/**
 * Auth middleware - redirects to login if not authenticated
 */

import { useAuthStore } from "@loan-app/auth";

export default defineNuxtRouteMiddleware(async (to, _from) => {
  const authStore = useAuthStore();

  // Public routes that don't require authentication
  const publicRoutes = ["/login", "/register", "/forgot-password"];

  if (publicRoutes.includes(to.path)) {
    if (authStore.isAuthenticated) {
      return navigateTo("/dashboard");
    }
    return;
  }

  // Protected route - check authentication
  if (!authStore.isAuthenticated) {
    return navigateTo("/login");
  }
});
