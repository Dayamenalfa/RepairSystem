import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import type { ReactNode } from 'react'
import { TOKEN_STORAGE_KEY, UNAUTHORIZED_EVENT } from '@/lib/http'
import { authService } from '@/services/authService'
import type { LoginResponse, Rol, Usuario } from '@/types'

interface AuthContextValue {
  usuario: Usuario | null
  token: string | null
  isAuthenticated: boolean
  isLoading: boolean
  login: (email: string, password: string) => Promise<LoginResponse>
  logout: () => Promise<void>
}

const AuthContext = createContext<AuthContextValue | null>(null)

export function homeRouteForRole(rol: Rol): string {
  switch (rol) {
    case 'CLIENTE':
      return '/cliente/inicio'
    case 'TECNICO':
      return '/taller/inicio'
    case 'ADMIN':
      return '/admin/tecnicos'
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [usuario, setUsuario] = useState<Usuario | null>(null)
  const [token, setToken] = useState<string | null>(() => localStorage.getItem(TOKEN_STORAGE_KEY))
  const [isLoading, setIsLoading] = useState<boolean>(() =>
    Boolean(localStorage.getItem(TOKEN_STORAGE_KEY)),
  )

  useEffect(() => {
    if (!token || usuario) {
      setIsLoading(false)
      return
    }
    let cancelled = false

    const fetchUser = async () => {
      try {
        const u = await authService.me()
        if (!cancelled) setUsuario(u)
      } catch {
        if (cancelled) return
        localStorage.removeItem(TOKEN_STORAGE_KEY)
        setUsuario(null)
        setToken(null)
      } finally {
        if (!cancelled) setIsLoading(false)
      }
    }

    fetchUser()

    return () => {
      cancelled = true
    }
  }, [token, usuario])

  // ... (el resto del archivo se mantiene igual)

  useEffect(() => {
    const handler = () => {
      setUsuario(null)
      setToken(null)
    }
    window.addEventListener(UNAUTHORIZED_EVENT, handler)
    return () => {
      window.removeEventListener(UNAUTHORIZED_EVENT, handler)
    }
  }, [])

  const login = useCallback(async (email: string, password: string) => {
    const res = await authService.login({ email, password })
    localStorage.setItem(TOKEN_STORAGE_KEY, res.token)
    setToken(res.token)
    setUsuario(res.usuario)
    return res
  }, [])

  const logout = useCallback(async () => {
    try {
      await authService.logout()
    } catch {
      // Ignorar: la sesión local se limpia igual.
    } finally {
      localStorage.removeItem(TOKEN_STORAGE_KEY)
      setUsuario(null)
      setToken(null)
    }
  }, [])

  const value = useMemo<AuthContextValue>(
    () => ({
      usuario,
      token,
      isAuthenticated: Boolean(usuario),
      isLoading,
      login,
      logout,
    }),
    [usuario, token, isLoading, login, logout],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth debe usarse dentro de AuthProvider')
  return ctx
}
