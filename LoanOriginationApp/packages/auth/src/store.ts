/**
 * Auth store using Pinia
 */

import { defineStore } from "pinia";
import { ref, computed } from "vue";
import type { UserDTO, LoginRequest, ApiResponse, LoginResponse } from "@loan-app/shared";
import { friendlyError } from "@loan-app/shared";
import { decodeJwt, isTokenExpired } from "./jwt";
import { getStorageAdapter } from "./storage";

interface AuthState {
  accessToken: string | null;
  refreshToken: string | null;
  user: UserDTO | null;
  isAuthenticated: boolean;
  loading: boolean;
  error: string | null;
}

export const useAuthStore = defineStore("auth", () => {
  // State
  const accessToken = ref<string | null>(null);
  const refreshToken = ref<string | null>(null);
  const user = ref<UserDTO | null>(null);
  const loading = ref(false);
  const error = ref<string | null>(null);

  // Getters
  const isAuthenticated = computed(
    () => !!accessToken.value && !isTokenExpired(accessToken.value),
  );

  // Actions
  const initializeAuth = async () => {
    const storage = await getStorageAdapter();
    const storedToken = await storage.getToken("accessToken");

    if (storedToken && !isTokenExpired(storedToken)) {
      accessToken.value = storedToken;
      const payload = decodeJwt(storedToken);
      if (payload) {
        user.value = {
          id: payload.sub,
          email: payload.email,
          name: payload.name,
          role: (payload.role as any) || "customer",
          createdAt: new Date().toISOString(),
        };
      }
    }
  };

  const login = async (credentials: LoginRequest) => {
    loading.value = true;
    error.value = null;

    try {
      const config = useRuntimeConfig();
      const endpoint = new URL(
        "/api/v1/auth/login",
        config.public.apiBase,
      ).toString();

      // BFF wraps all responses in ApiResponse<T>; unwrap .data
      const envelope = await $fetch<ApiResponse<LoginResponse>>(endpoint, {
        method: "POST",
        body: credentials,
      });

      const tokenData = envelope.data;
      if (!tokenData?.accessToken) {
        throw new Error(envelope.message || "Login failed");
      }

      const storage = await getStorageAdapter();
      await storage.setToken("accessToken", tokenData.accessToken);
      if (tokenData.refreshToken) {
        await storage.setToken("refreshToken", tokenData.refreshToken);
      }

      accessToken.value = tokenData.accessToken;
      refreshToken.value = tokenData.refreshToken ?? null;

      // Prefer user object from response; fall back to JWT decode
      if (tokenData.user) {
        user.value = {
          id: tokenData.user.userId,
          email: tokenData.user.email,
          name: tokenData.user.name ?? tokenData.user.email.split("@")[0],
          role: (tokenData.user.role?.toLowerCase() as any) || "customer",
          createdAt: new Date().toISOString(),
        };
      } else {
        const payload = decodeJwt(tokenData.accessToken);
        if (payload) {
          user.value = {
            id: payload.sub,
            email: payload.email,
            name: payload.name ?? (payload.email as string)?.split("@")[0],
            role: (payload.role as any) || "customer",
            createdAt: new Date().toISOString(),
          };
        }
      }
    } catch (err: unknown) {
      error.value = friendlyError(err);
      throw new Error(error.value);
    } finally {
      loading.value = false;
    }
  };

  const logout = async () => {
    const storage = await getStorageAdapter();
    await storage.removeToken("accessToken");
    await storage.removeToken("refreshToken");

    accessToken.value = null;
    refreshToken.value = null;
    user.value = null;
    error.value = null;
  };

  const refreshAccessToken = async () => {
    if (!refreshToken.value) return;

    try {
      const config = useRuntimeConfig();
      const endpoint = new URL(
        "/api/v1/auth/refresh",
        config.public.apiBase,
      ).toString();

      const envelope = await $fetch<ApiResponse<LoginResponse>>(endpoint, {
        method: "POST",
        body: { refreshToken: refreshToken.value },
      });

      const tokenData = envelope.data;
      if (!tokenData?.accessToken) {
        throw new Error(envelope.message || "Token refresh failed");
      }

      const storage = await getStorageAdapter();
      await storage.setToken("accessToken", tokenData.accessToken);
      if (tokenData.refreshToken) {
        await storage.setToken("refreshToken", tokenData.refreshToken);
      }

      accessToken.value = tokenData.accessToken;
      if (tokenData.refreshToken) {
        refreshToken.value = tokenData.refreshToken;
      }
    } catch (err: unknown) {
      await logout();
      throw new Error(friendlyError(err));
    }
  };

  const getToken = (): string | null => accessToken.value;

  return {
    accessToken,
    refreshToken,
    user,
    loading,
    error,
    isAuthenticated,
    initializeAuth,
    login,
    logout,
    refreshAccessToken,
    getToken,
  };
});
