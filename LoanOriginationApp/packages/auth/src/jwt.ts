/**
 * JWT token utilities
 */

export interface JwtPayload {
  sub: string; // Subject (user ID)
  email: string;
  name?: string;
  role?: string;
  iat: number; // Issued at
  exp: number; // Expiration
  iss?: string; // Issuer
}

/**
 * Decode JWT payload without verification (client-side only)
 * WARNING: This does NOT verify the signature.
 * Signature verification must happen on the backend.
 */
export const decodeJwt = (token: string): JwtPayload | null => {
  try {
    const parts = token.split(".");
    if (parts.length !== 3) {
      return null;
    }

    const decoded = JSON.parse(atob(parts[1]));
    return decoded;
  } catch {
    return null;
  }
};

/**
 * Check if JWT token is expired
 */
export const isTokenExpired = (token: string): boolean => {
  const payload = decodeJwt(token);
  if (!payload) return true;

  const now = Math.floor(Date.now() / 1000);
  return payload.exp < now;
};

/**
 * Get token expiration time
 */
export const getTokenExpiresIn = (token: string): number | null => {
  const payload = decodeJwt(token);
  if (!payload) return null;

  const now = Math.floor(Date.now() / 1000);
  return Math.max(0, payload.exp - now);
};
