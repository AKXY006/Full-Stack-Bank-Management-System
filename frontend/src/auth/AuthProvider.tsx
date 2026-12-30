import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import type { PropsWithChildren } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { authApi } from '../api/auth'
import { configureApi, setAccessToken } from '../api/client'
import type { AuthResponse, User } from '../types/api'
import { AuthContext } from './context'
import type { AuthStatus } from './context'
import { refreshTokenStorage } from './tokens'

export function AuthProvider({ children }: PropsWithChildren) {
  const queryClient = useQueryClient()
  const [status, setStatus] = useState<AuthStatus>(() =>
    refreshTokenStorage.read() ? 'loading' : 'anonymous',
  )
  const [user, setUser] = useState<User | null>(null)
  const bootRef = useRef<Promise<void> | null>(null)

  const applySession = useCallback((session: AuthResponse) => {
    refreshTokenStorage.write(session.refreshToken)
    setAccessToken(session.token)
    setUser(session.user)
    setStatus('authenticated')
  }, [])

  const clearSession = useCallback(() => {
    refreshTokenStorage.clear()
    setAccessToken(null)
    setUser(null)
    setStatus('anonymous')
    queryClient.clear()
  }, [queryClient])

  const refreshSession = useCallback(async (): Promise<string | null> => {
    const stored = refreshTokenStorage.read()
    if (!stored) {
      return null
    }
    try {
      const session = await authApi.refresh(stored)
      applySession(session)
      return session.token
    } catch {
      clearSession()
      return null
    }
  }, [applySession, clearSession])

  const login = useCallback(
    async (payload: { email: string; password: string }) => {
      const session = await authApi.login(payload)
      applySession(session)
    },
    [applySession],
  )

  const register = useCallback(
    async (payload: { fullName: string; email: string; password: string; phone?: string }) => {
      const session = await authApi.register(payload)
      applySession(session)
    },
    [applySession],
  )

  const logout = useCallback(() => {
    const stored = refreshTokenStorage.read()
    // Call the API while the in-memory access token is still attached so the
    // backend can revoke the refresh token, then clear the local session.
    if (stored) {
      void authApi.logout(stored).catch(() => undefined)
    }
    clearSession()
  }, [clearSession])

  const refreshUser = useCallback(async () => {
    try {
      const current = await authApi.me()
      setUser(current)
      return current
    } catch {
      return null
    }
  }, [])

  // Restore the session on a hard reload using the rotating refresh token.
  // Initial status is "loading" only when a refresh token was found at mount.
  useEffect(() => {
    if (bootRef.current || status !== 'loading') {
      return
    }
    bootRef.current = (async () => {
      const token = await refreshSession()
      if (!token) {
        setStatus('anonymous')
      }
    })()
  }, [refreshSession, status])

  useEffect(() => {
    configureApi({ onRefresh: refreshSession, onSessionExpired: clearSession })
  }, [refreshSession, clearSession])

  const value = useMemo(
    () => ({
      status,
      user,
      isAdmin: user?.role === 'ADMIN',
      login,
      register,
      logout,
      refreshUser,
    }),
    [status, user, login, register, logout, refreshUser],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
