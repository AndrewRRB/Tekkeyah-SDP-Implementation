import { SESSION_STORAGE_KEY, tokenStore } from './tokenStore';

/**
 * Base HTTP API client for Tekkeyah REST services.
 * The Spring backend reports errors as { "error": "..." }.
 * Sends the login token; when the server no longer accepts it (401) the user is signed out.
 */
const BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

const signOutToLogin = () => {
  tokenStore.clear();
  try {
    localStorage.removeItem(SESSION_STORAGE_KEY);
  } catch {
    // Storage unavailable
  }
  window.location.assign('/auth');
};

/** responseType: 'json' (default) or 'text' for plain-text downloads such as receipts. */
export async function apiClient(endpoint, { method = 'GET', body, headers = {}, responseType = 'json' } = {}) {
  // Login / sign-up need no token, and their 401 means a wrong password, not an expired login
  const token = endpoint.startsWith('/auth/') ? null : tokenStore.get();
  const config = {
    method,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...headers,
    },
  };

  if (body) {
    config.body = JSON.stringify(body);
  }

  const res = await fetch(`${BASE_URL}${endpoint}`, config);
  if (!res.ok) {
    if (res.status === 401 && token) signOutToLogin();
    const errorData = await res.json().catch(() => ({}));
    throw new Error(errorData.error || errorData.message || `Request failed with status ${res.status}`);
  }
  const text = await res.text();
  if (responseType === 'text') return text;
  return text ? JSON.parse(text) : null; // e.g. 204, or 202 for a sent message
}
