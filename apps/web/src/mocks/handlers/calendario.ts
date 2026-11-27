import { recalcularAgenda } from '../agenda'
import { db } from '../db'
import { HttpError, ok, type RouteDef } from '.'

export const calendarioRoutes: RouteDef[] = [
  {
    method: 'GET',
    path: '/calendario',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const eventos = recalcularAgenda()
      const hoy = new Date()
      const desde = ctx.query.desde ? new Date(`${ctx.query.desde}T00:00:00`) : hoy
      const hasta = ctx.query.hasta
        ? new Date(`${ctx.query.hasta}T23:59:59`)
        : new Date(hoy.getTime() + 30 * 86_400_000)
      if (hasta < desde) throw new HttpError(400, '"hasta" no puede ser anterior a "desde"')
      return ok(eventos.filter((e) => new Date(e.fin) >= desde && new Date(e.inicio) <= hasta))
    },
  },
  {
    method: 'GET',
    path: '/calendario/disponibilidad',
    roles: ['TECNICO', 'CLIENTE'],
    handler: (ctx) => {
      const horas = Number(ctx.query.horas)
      if (!(horas >= 0 && horas <= 500))
        throw new HttpError(400, 'Las horas deben estar entre 0 y 500')
      const eventos = recalcularAgenda()
      const ultimo = eventos.length ? new Date(eventos[eventos.length - 1].fin) : new Date()
      const dias = Math.ceil((horas + 0.001) / db.configuracion.horasPorDia)
      ultimo.setDate(ultimo.getDate() + dias)
      return ok({ horas, fechaEntregaEstimada: ultimo.toISOString() })
    },
  },
]
