/**
 * API base for axios + fetch (OAuth).
 * - Explicit VITE_API_BASE_URL wins (e.g. production static UI on :3000 → set to http://localhost:8080/api).
 * - Vite dev: call Spring directly on :8080 (CORS is open on /api/**). Avoids flaky /api proxy and localhost→::1 issues on Windows.
 * - Production build same-origin (e.g. UI served by Spring): relative /api.
 */
export function getApiBaseUrl() {
  const v = import.meta.env.VITE_API_BASE_URL;
  if (typeof v === "string" && v.trim() !== "") {
    return v.trim();
  }
  if (typeof window !== "undefined" && import.meta.env.DEV) {
    const h = window.location.hostname === "127.0.0.1" ? "127.0.0.1" : "localhost";
    return `http://${h}:8080/api`;
  }
  return "/api";
}

/** Origin for SockJS (no path). */
export function getWsOrigin() {
  const v = import.meta.env.VITE_WS_BASE_URL;
  if (typeof v === "string" && v.trim() !== "") {
    return v.trim().replace(/\/$/, "");
  }
  const api = getApiBaseUrl();
  if (api.startsWith("http")) {
    return api.replace(/\/api\/?$/, "") || "http://localhost:8080";
  }
  return typeof window !== "undefined" ? window.location.origin : "http://localhost:8080";
}
