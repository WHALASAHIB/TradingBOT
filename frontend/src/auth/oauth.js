import { getApiBaseUrl } from "../config/env";

const ACCESS_KEY = "tb_access_token";
const REFRESH_KEY = "tb_refresh_token";
const EXPIRES_KEY = "tb_access_expires_at_ms";
const TIMER_KEY = "tb_refresh_timer_id";

function enabled() {
  return String(import.meta.env.VITE_OAUTH_ENABLED ?? "true").toLowerCase() !== "false";
}

export function getAccessToken() {
  return sessionStorage.getItem(ACCESS_KEY);
}

function clearTimer() {
  const id = sessionStorage.getItem(TIMER_KEY);
  if (id) {
    clearTimeout(Number(id));
    sessionStorage.removeItem(TIMER_KEY);
  }
}

function scheduleRefresh(expiresInSeconds) {
  clearTimer();
  const ttlMs = Math.max(5_000, Math.floor(Number(expiresInSeconds || 60) * 1000 * 0.75));
  const timerId = window.setTimeout(() => {
    refreshTokens().catch(() => {
      // If refresh fails, try password grant once (demo convenience)
      passwordGrant().catch(() => {});
    });
  }, ttlMs);
  sessionStorage.setItem(TIMER_KEY, String(timerId));
}

export async function passwordGrant() {
  if (!enabled()) {
    return null;
  }

  const clientId = import.meta.env.VITE_OAUTH_CLIENT_ID || "demo-client";
  const clientSecret = import.meta.env.VITE_OAUTH_CLIENT_SECRET || "demo-secret";
  const username = import.meta.env.VITE_OAUTH_USERNAME || "demo";
  const password = import.meta.env.VITE_OAUTH_PASSWORD || "demo";

  const res = await fetch(`${getApiBaseUrl()}/oauth/token`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      grant_type: "password",
      client_id: clientId,
      client_secret: clientSecret,
      username,
      password,
      scope: "market.read trade.write"
    })
  });

  if (!res.ok) {
    throw new Error(`oauth password grant failed: ${res.status}`);
  }

  const data = await res.json();
  sessionStorage.setItem(ACCESS_KEY, data.access_token);
  sessionStorage.setItem(REFRESH_KEY, data.refresh_token);
  sessionStorage.setItem(EXPIRES_KEY, String(Date.now() + Number(data.expires_in || 60) * 1000));
  scheduleRefresh(data.expires_in);
  return data;
}

export async function refreshTokens() {
  if (!enabled()) {
    return null;
  }

  const refresh = sessionStorage.getItem(REFRESH_KEY);
  if (!refresh) {
    return passwordGrant();
  }

  const clientId = import.meta.env.VITE_OAUTH_CLIENT_ID || "demo-client";
  const clientSecret = import.meta.env.VITE_OAUTH_CLIENT_SECRET || "demo-secret";

  const res = await fetch(`${getApiBaseUrl()}/oauth/token`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      grant_type: "refresh_token",
      client_id: clientId,
      client_secret: clientSecret,
      refresh_token: refresh
    })
  });

  if (!res.ok) {
    sessionStorage.removeItem(ACCESS_KEY);
    sessionStorage.removeItem(REFRESH_KEY);
    return passwordGrant();
  }

  const data = await res.json();
  sessionStorage.setItem(ACCESS_KEY, data.access_token);
  if (data.refresh_token) {
    sessionStorage.setItem(REFRESH_KEY, data.refresh_token);
  }
  sessionStorage.setItem(EXPIRES_KEY, String(Date.now() + Number(data.expires_in || 60) * 1000));
  scheduleRefresh(data.expires_in);
  return data;
}

export async function bootstrapOAuth() {
  if (!enabled()) {
    return null;
  }

  const existing = getAccessToken();
  const expiresAt = Number(sessionStorage.getItem(EXPIRES_KEY) || 0);
  if (existing && expiresAt > Date.now() + 5_000) {
    scheduleRefresh(Math.max(10, Math.floor((expiresAt - Date.now()) / 1000)));
    return { access_token: existing };
  }

  try {
    return await refreshTokens();
  } catch {
    return await passwordGrant();
  }
}
