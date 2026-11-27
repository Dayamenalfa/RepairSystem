import { db } from '../db'
import { ok, type RouteDef } from '.'

export const tallerRoutes: RouteDef[] = [
  {
    method: 'GET',
    path: '/taller/configuracion',
    roles: ['TECNICO', 'CLIENTE'],
    handler: (ctx) => {
      // El cliente no ve la tarifa ni el margen (son datos internos).
      if (ctx.user?.rol === 'CLIENTE') {
        return ok({ ...db.configuracion, tarifaHora: null, margenPorcentaje: null })
      }
      return ok(db.configuracion)
    },
  },
]
