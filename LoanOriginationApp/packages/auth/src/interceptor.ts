/**
 * API interceptor for automatic JWT injection
 */

import type { ApiResponse, LoginResponse } from "@loan-app/shared";
import { friendlyError } from "@loan-app/shared";
import { isTokenExpired } from "./jwt";
import type { StorageAdapter } from "./storage";

export interface InterceptorConfig {
  storage: StorageAdapter;
  apiBase: string;
  tokenRefreshPath?: string;
}

/**
 * Create an ofetch instance with JWT interceptor
 */
export const createAuthenticatedFetch = (config: InterceptorConfig) => {
  let refreshPromise: Promise<string | null> | null = null;

  return $fetch.create({
    baseURL: config.apiBase,
    onRequest: async ({ request, options }) => {
      const token = await config.storage.getToken("accessToken");

      if (token) {
        // Check if token is expired and needs refresh
        if (isTokenExpired(token)) {
          const newToken = await refreshAccessToken(config, refreshPromise);
          if (newToken) {
            refreshPromise = null;
          }
        }

        const currentToken = await config.storage.getToken("accessToken");
        if (currentToken) {
          options.headers = {
            ...options.headers,
            Authorization: `Bearer ${currentToken}`,
          };
        }
      }
    },

    onResponseError: async ({ response }) => {
      if (response.status === 401) {
        const newToken = await refreshAccessToken(config, refreshPromise);
        if (newToken) {
          refreshPromise = null;
          // Retry the request with new token
          // This should be handled by the caller
        }
      }
    },
  });
};

/**
 * Refresh access token using refresh token
 */
const refreshAccessToken = async (
  config: InterceptorConfig,
  refreshPromise: Promise<string | null> | null,
): Promise<string | null> => {
  // Return existing refresh promise if one is already in flight
  if (refreshPromise) {
    return refreshPromise;
  }

  const newRefreshPromise = (async () => {
    try {
      const refreshToken = await config.storage.getToken("refreshToken");
      if (!refreshToken) {
        return null;
      }

      const refreshPath = config.tokenRefreshPath || "/api/v1/auth/refresh";
      // BFF wraps responses in ApiResponse<LoginResponse>; unwrap .data
      const envelope = await $fetch<ApiResponse<LoginResponse>>(refreshPath, {
        baseURL: config.apiBase,
        method: "POST",
        body: { refreshToken },
      });

      const tokenData = envelope.data;
      if (tokenData?.accessToken) {
        await config.storage.setToken("accessToken", tokenData.accessToken);
        if (tokenData.refreshToken) {
          await config.storage.setToken("refreshToken", tokenData.refreshToken);
        }
        return tokenData.accessToken;
      }

      return null;
    } catch (err: unknown) {
      // Refresh failed — clear tokens so the user is sent back to login
      await config.storage.removeToken("accessToken");
      await config.storage.removeToken("refreshToken");
      console.warn("[auth] Token refresh failed:", friendlyError(err));
      return null;
    }
  })();

  return newRefreshPromise;
};
