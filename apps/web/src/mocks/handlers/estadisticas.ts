import { isSameDay } from 'date-fns'
import { recalcularAgenda } from '../agenda'
import { db } from '../db'
import { ok, type RouteDef } from '.'
import type { ResumenEstadisticas } from '@/types'

export const estadisticasRoutes: RouteDef[] = [
  {
    method: 'GET',
    path: '/estadisticas/resumen',
    roles: ['TECNICO'],
    handler: () => {
      const eventos = recalcularAgenda()
      const hoy = new Date()
      const resenas = db.ordenes.flatMap((o) => (o.resena ? [o.resena] : []))
      const promedio = resenas.length
        ? Math.round((resenas.reduce((s, r) => s + r.calificacion, 0) / resenas.length) * 10) / 10
        : null
      const resumen: ResumenEstadisticas = {
        ordenesEnProceso: db.ordenes.filter((o) => o.grupo === 'EN_PROCESO').length,
        ordenesNoIniciadas: db.ordenes.filter((o) => o.grupo === 'NO_INICIADA').length,
        entregasHoy: eventos.filter((e) => isSameDay(new Date(e.fin), hoy)).length,
        alertasStock: db.materiales.filter((m) => m.activo && m.stock <= m.stockMinimo).length,
        satisfaccionPromedio: promedio,
        totalResenas: resenas.length,
        domiciliosPendientes: db.domicilios.filter((d) => d.estado === 'PENDIENTE').length,
        cotizacionesPorRevisar: db.cotizaciones.filter((c) => c.estado === 'PENDIENTE_REVISION')
          .length,
        mensajesSinLeer: db.conversaciones.reduce((s, c) => s + c.noLeidos, 0),
      }
      return ok(resumen)
    },
  },
]
