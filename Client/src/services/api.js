/**
 * Base HTTP API client for Tekkeyah REST services.
 * The Spring backend reports errors as { "error": "..." }.
 */
const BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

/**
 * responseType: 'json' (default) or 'text' for plain-text downloads such as receipts.
 */
export async function apiClient(endpoint, { method = 'GET', body, headers = {}, responseType = 'json' } = {}) {
  const config = {
    method,
    headers: {
      'Content-Type': 'application/json',
      ...headers,
    },
  };

  if (body) {
    config.body = JSON.stringify(body);
  }

  const res = await fetch(`${BASE_URL}${endpoint}`, config);
  if (!res.ok) {
    const errorData = await res.json().catch(() => ({}));
    throw new Error(errorData.error || errorData.message || `Request failed with status ${res.status}`);
  }
  // 204, and 202 from "send reminders", have no body
  const text = await res.text();
  if (responseType === 'text') {
    return text;
  }
  return text ? JSON.parse(text) : null;
}
