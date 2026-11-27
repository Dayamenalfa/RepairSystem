import { db } from '../db'
import { ok, type RouteDef } from '.'
export const noticiasRoutes: RouteDef[] = [
  {
    method: 'GET',
    path: '/noticias',
    roles: ['CLIENTE', 'TECNICO'],
    handler: () => {
      const ahora = new Date()
      const vigentes = db.noticias.filter((n) => n.vigente && new Date(n.publicadaDesde) <= ahora)
      return ok(vigentes)
    },
  },
]
