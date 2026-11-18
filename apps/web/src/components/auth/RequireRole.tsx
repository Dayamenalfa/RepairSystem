import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { homeRouteForRole, useAuth } from '@/contexts/AuthContext'
import type { Rol } from '@/types'

interface RequireRoleProps {
  rol: Rol
}

export function RequireRole({ rol }: RequireRoleProps) {
  const { usuario, isLoading } = useAuth()
  const location = useLocation()

  if (isLoading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-canvas">
        <p className="text-body-sm text-ash">Verificando sesión…</p>
      </div>
    )
  }

  if (!usuario) {
    return <Navigate to="/login" replace state={{ from: location }} />
  }

  if (usuario.rol !== rol) {
    return <Navigate to={homeRouteForRole(usuario.rol)} replace />
  }

  return <Outlet />
}
