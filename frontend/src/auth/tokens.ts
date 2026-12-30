const REFRESH_TOKEN_KEY = 'bankly.refresh-token'

/**
 * Refresh tokens live in sessionStorage: they disappear when the tab closes,
 * which limits the blast radius of an XSS issue compared with localStorage.
 * Access tokens are kept in memory only (see api/client.ts).
 */
export const refreshTokenStorage = {
  read(): string | null {
    try {
      return window.sessionStorage.getItem(REFRESH_TOKEN_KEY)
    } catch {
      return null
    }
  },
  write(token: string): void {
    try {
      window.sessionStorage.setItem(REFRESH_TOKEN_KEY, token)
    } catch {
      // Storage can be unavailable in private browsing; the session then
      // simply lasts until the page is reloaded.
    }
  },
  clear(): void {
    try {
      window.sessionStorage.removeItem(REFRESH_TOKEN_KEY)
    } catch {
      // ignore
    }
  },
}
