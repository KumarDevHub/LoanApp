/**
 * API composable for making authenticated requests
 */

import { useAuthStore } from "@loan-app/auth";

export const useApi = () => {
  const config = useRuntimeConfig();
  const authStore = useAuthStore();

  const api = $fetch.create({
    baseURL: config.public.apiBase,
    onRequest: ({ request, options }) => {
      const token = authStore.getToken();
      if (token) {
        options.headers = {
          ...options.headers,
          Authorization: `Bearer ${token}`,
        };
      }
    },
  });

  return api;
};
