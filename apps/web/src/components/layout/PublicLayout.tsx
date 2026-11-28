import { Link, Outlet } from 'react-router-dom'
import { homeRouteForRole, useAuth } from '@/contexts/AuthContext'

export function PublicLayout() {
  const { usuario } = useAuth()
  return (
    <div className="flex min-h-screen flex-col bg-canvas">
      <header className="border-b border-concrete">
        <div className="mx-auto flex max-w-page items-center justify-between px-4 py-3 sm:px-6 sm:py-4">
          <Link to="/" className="text-body font-bold text-carbon whitespace-nowrap">
            RepairSystem
          </Link>
          <nav
            aria-label="Navegación principal"
            className="flex items-center gap-3 text-xs sm:gap-4 sm:text-body-sm"
          >
            {usuario ? (
              <Link
                to={homeRouteForRole(usuario.rol)}
                className="text-carbon hover:underline whitespace-nowrap"
              >
                Ir a mi cuenta
              </Link>
            ) : (
              <>
                <Link to="/login" className="text-carbon hover:underline whitespace-nowrap">
                  Iniciar sesión
                </Link>
                <Link to="/registro" className="text-carbon hover:underline whitespace-nowrap">
                  Registrarme
                </Link>
              </>
            )}
          </nav>
        </div>
      </header>
      <main className="flex-1">
        <Outlet />
      </main>
      <footer className="border-t border-concrete bg-carbon text-canvas">
        <div className="mx-auto flex max-w-page flex-wrap items-center justify-between gap-4 px-6 py-6 text-body-sm">
          <p>© {new Date().getFullYear()} RepairSystem · Valledupar, Colombia</p>
          <nav aria-label="Enlaces del pie de página" className="flex gap-4">
            <Link to="/privacidad" className="hover:underline focus-visible:outline-canvas">
              Privacidad
            </Link>
          </nav>
        </div>
      </footer>
    </div>
  )
}
