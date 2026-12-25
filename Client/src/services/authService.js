import { apiClient } from './api';
import { SESSION_STORAGE_KEY, tokenStore } from './tokenStore';

export const authService = {
  /**
   * Log in with email + password. Throws with the server's message on failure.
   */
  async login({ email, password }) {
    const response = await apiClient('/auth/login', {
      method: 'POST',
      body: { email, password },
    });
    return this.startSession(response);
  },

  /**
   * Create an account.
   * role: 'DONOR' | 'VOLUNTEER' | 'BENEFICIARY'
   * channel: 'EMAIL' | 'SMS' | 'WHATSAPP' | 'SOCIAL_MEDIA'
   * countryCode: '+20', phone: national number as typed
   */
  async register({ fullName, email, password, countryCode, phone, channel, role = 'DONOR' }) {
    const response = await apiClient('/auth/signup', {
      method: 'POST',
      body: { fullName, email, password, countryCode, phone, channel, role },
    });
    return this.startSession(response);
  },

  /** Sends a 6-digit reset code. Succeeds even when no account has this email. */
  forgotPassword(email) {
    return apiClient('/auth/forgot-password', { method: 'POST', body: { email } });
  },

  /** Changes the password with the code from forgotPassword(). Signs the user out everywhere. */
  resetPassword({ email, code, newPassword }) {
    return apiClient('/auth/reset-password', { method: 'POST', body: { email, code, newPassword } });
  },

  /** Splits the login response: the token goes to tokenStore, the user becomes the session. */
  startSession({ token, ...user }) {
    tokenStore.set(token);
    this.setSession(user);
    return user;
  },

  isSignedIn() {
    return Boolean(tokenStore.get());
  },

  /**
   * Get active user session
   */
  getCurrentUser() {
    try {
      const raw = localStorage.getItem(SESSION_STORAGE_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  },

  setSession(user) {
    try {
      // The token never goes into the session (account responses carry token: null)
      localStorage.setItem(SESSION_STORAGE_KEY, JSON.stringify({ ...user, token: undefined }));
    } catch {
      // Storage unavailable
    }
  },

  logout() {
    // Tell the server to forget the token too; signing out here must not wait for it or fail on it
    const token = tokenStore.get();
    if (token) {
      apiClient('/auth/logout', { method: 'POST', headers: { Authorization: `Bearer ${token}` } }).catch(() => {});
    }
    tokenStore.clear();
    try {
      localStorage.removeItem(SESSION_STORAGE_KEY);
    } catch {
      // Storage unavailable
    }
  },
};
