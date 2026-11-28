import { Link } from 'react-router-dom'
import { homeRouteForRole, useAuth } from '@/contexts/AuthContext'

export function NotFoundPage() {
  const { usuario } = useAuth()
  return (
    <div className="mx-auto max-w-page px-6 py-hero text-center">
      <p className="text-display text-ash">404</p>
      <h1 className="mt-2 text-heading text-carbon">Página no encontrada</h1>
      <p className="mx-auto mt-4 max-w-md text-body text-ash">
        La dirección que escribiste no existe o la página fue movida. Revisa que esté bien escrita o
        vuelve al inicio.
      </p>
      <div className="mt-8 flex flex-wrap justify-center gap-3">
        <Link
          to="/"
          className="border border-carbon bg-carbon px-8 py-3 text-body-sm text-canvas hover:bg-canvas hover:text-carbon"
        >
          Ir al inicio
        </Link>
        {usuario && (
          <Link
            to={homeRouteForRole(usuario.rol)}
            className="border border-carbon bg-canvas px-8 py-3 text-body-sm text-carbon hover:bg-carbon hover:text-canvas"
          >
            Ir a mi cuenta
          </Link>
        )}
      </div>
    </div>
  )
}
