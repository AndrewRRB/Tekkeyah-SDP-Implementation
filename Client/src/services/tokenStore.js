/** Where the login token lives. Kept apart from the user session so it is never rendered or merged. */
const TOKEN_STORAGE_KEY = 'tekkeyah_token';
export const SESSION_STORAGE_KEY = 'tekkeyah_user_session';

export const tokenStore = {
  get() {
    try {
      return localStorage.getItem(TOKEN_STORAGE_KEY);
    } catch {
      return null;
    }
  },

  set(token) {
    try {
      localStorage.setItem(TOKEN_STORAGE_KEY, token);
    } catch {
      // Storage unavailable
    }
  },

  clear() {
    try {
      localStorage.removeItem(TOKEN_STORAGE_KEY);
    } catch {
      // Storage unavailable
    }
  },
};
