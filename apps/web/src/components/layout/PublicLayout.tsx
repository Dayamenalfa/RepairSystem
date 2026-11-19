import { Link, Outlet } from 'react-router-dom'
import { homeRouteForRole, useAuth } from '@/contexts/AuthContext'

export function PublicLayout() {
  const { usuario } = useAuth()
  return (
    <div className="flex min-h-screen flex-col bg-canvas">
      <header className="border-b border-concrete">
        <div className="mx-auto flex max-w-page items-center justify-between px-6 py-4">
          <Link to="/" className="text-body font-semibold text-carbon">
            RepairSystem
          </Link>
          <nav className="flex items-center gap-4 text-body-sm">
            {usuario ? (
              <Link to={homeRouteForRole(usuario.rol)} className="text-carbon hover:underline">
                Ir a mi cuenta
              </Link>
            ) : (
              <>
                <Link to="/login" className="text-carbon hover:underline">
                  Iniciar sesión
                </Link>
                <Link to="/registro" className="text-carbon hover:underline">
                  Registrarme
                </Link>
              </>
            )}
          </nav>
        </div>
      </header>
      <div className="flex-1">
        <Outlet />
      </div>
      <footer className="border-t border-concrete bg-carbon text-canvas">
        <div className="mx-auto flex max-w-page flex-wrap items-center justify-between gap-4 px-6 py-6 text-body-sm">
          <p>© {new Date().getFullYear()} RepairSystem · Valledupar, Colombia</p>
          <nav className="flex gap-4">
            <Link to="/privacidad" className="hover:underline">
              Privacidad
            </Link>
          </nav>
        </div>
      </footer>
    </div>
  )
}
