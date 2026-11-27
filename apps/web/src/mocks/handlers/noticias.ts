import { db } from '../db'
import { HttpError, noContent, ok, type RouteDef } from '.'

export const noticiasRoutes: RouteDef[] = [
  {
    method: 'GET',
    path: '/noticias',
    roles: ['CLIENTE', 'TECNICO'],
    handler: (ctx) => {
      const ahora = new Date()
      const vigentes = db.noticias.filter((n) => n.vigente && new Date(n.publicadaDesde) <= ahora)

      if (ctx.user?.rol === 'CLIENTE') {
        return ok(vigentes)
      }
      // El técnico ve todas
      return ok(db.noticias)
    },
  },
  {
    method: 'PATCH',
    path: '/noticias/:id/vista',
    roles: ['CLIENTE'],
    handler: (ctx) => {
      const id = Number(ctx.pathParams.id)
      const noticia = db.noticias.find((n) => n.id === id)

      if (!noticia || !noticia.vigente) {
        throw new HttpError(404, 'Noticia no encontrada')
      }

      noticia.nueva = false
      return noContent()
    },
  },
  {
    method: 'PATCH',
    path: '/noticias/vistas',
    roles: ['CLIENTE'],
    handler: () => {
      db.noticias.forEach((n) => {
        if (n.vigente) n.nueva = false
      })
      return noContent()
    },
  },
]
