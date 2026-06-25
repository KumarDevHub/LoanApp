/**
 * API Response and Request types
 */

export interface ApiResponse<T> {
  success: boolean;
  data?: T;
  message?: string;
  error?: string;
  errorCode?: string;
  timestamp: string;
}

/** Matches the BFF's UserInfo DTO */
export interface UserInfo {
  userId: string;
  email: string;
  name?: string;
  role: string;
}

/** Matches the BFF's LoginResponse DTO (nested inside ApiResponse.data) */
export interface LoginResponse {
  accessToken: string;
  refreshToken?: string;
  expiresIn: number;
  tokenType?: string;
  user?: UserInfo;
}

export interface PaginatedResponse<T> {
  data: T[];
  total: number;
  page: number;
  pageSize: number;
  hasMore: boolean;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface TokenResponse {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
}

export interface RefreshTokenRequest {
  refreshToken: string;
}
