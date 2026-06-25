/**
 * Converts raw fetch / network errors into user-friendly messages.
 *
 * ofetch throws errors whose `.message` contains the raw URL and internal
 * details, e.g.:
 *   [POST] "http://localhost:8080/api/v1/auth/login": <no response> Failed to fetch
 *
 * This function strips those internals and returns a plain-English sentence
 * suitable for display in the UI.
 */
export function friendlyError(err: unknown): string {
  const raw = err instanceof Error ? err.message : String(err ?? "");

  // ── Network / connectivity ────────────────────────────────────────────────
  if (
    raw.includes("<no response>") ||
    raw.includes("Failed to fetch") ||
    raw.includes("fetch failed") ||
    raw.includes("NetworkError") ||
    raw.includes("ECONNREFUSED") ||
    raw.includes("ENOTFOUND")
  ) {
    return "Unable to reach the server. Please check your connection or try again later.";
  }

  if (raw.includes("timeout") || raw.includes("ETIMEDOUT") || raw.includes("ECONNABORTED")) {
    return "The request timed out. Please try again.";
  }

  // ── HTTP status codes ─────────────────────────────────────────────────────
  if (raw.includes("401") || raw.toLowerCase().includes("unauthorized")) {
    return "Your session has expired. Please log in again.";
  }

  if (raw.includes("403") || raw.toLowerCase().includes("forbidden")) {
    return "You don't have permission to perform this action.";
  }

  if (raw.includes("404")) {
    return "The requested resource was not found.";
  }

  if (raw.includes("409") || raw.toLowerCase().includes("conflict")) {
    return "A conflict occurred. The record may have already been updated.";
  }

  if (raw.includes("422") || raw.toLowerCase().includes("unprocessable")) {
    return "The submitted data is invalid. Please review your input and try again.";
  }

  if (raw.includes("429") || raw.toLowerCase().includes("too many requests")) {
    return "Too many requests. Please wait a moment before trying again.";
  }

  if (raw.includes("500")) {
    return "An internal server error occurred. Please try again shortly.";
  }

  if (raw.includes("502") || raw.includes("503") || raw.includes("504")) {
    return "The server is temporarily unavailable. Please try again later.";
  }

  // ── Strip ofetch URL prefix if present: [METHOD] "url": actual message ───
  // e.g. [POST] "http://...": Some message here
  const ofetchPattern = /^\[(?:GET|POST|PUT|PATCH|DELETE)\]\s+"[^"]+"\s*:\s*/i;
  const stripped = raw.replace(ofetchPattern, "").trim();

  // If stripping left something meaningful, return it; otherwise fall back.
  if (stripped && stripped !== raw && stripped.length > 0) {
    return stripped.charAt(0).toUpperCase() + stripped.slice(1);
  }

  return raw || "Something went wrong. Please try again.";
}
