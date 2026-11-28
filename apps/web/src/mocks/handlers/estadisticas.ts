import { addDays, differenceInCalendarDays, format, isSameDay, startOfDay } from 'date-fns'
import { recalcularAgenda } from '../agenda'
import { db } from '../db'
import { compras } from './materiales'
import { ok, type RouteDef } from '.'
import type {
  CargaTrabajo,
  EstadoOrden,
  Finanzas,
  OrdenDetalle,
  PeriodoEstadistica,
  ProyectosEstadistica,
  ResenasResponse,
  ResenaTecnico,
  ResumenEstadisticas,
  Satisfaccion,
} from '@/types'

const dia = (d: Date) => format(d, 'yyyy-MM-dd')

function ventana(periodo: string | undefined, porDefecto: PeriodoEstadistica) {
  const p: PeriodoEstadistica = periodo === 'SEMANA' || periodo === 'MES' ? periodo : porDefecto
  const hasta = startOfDay(new Date())
  const desde = addDays(hasta, p === 'SEMANA' ? -6 : -29)
  const dias = Array.from({ length: differenceInCalendarDays(hasta, desde) + 1 }, (_, i) =>
    dia(addDays(desde, i)),
  )
  return { periodo: p, desde: dia(desde), hasta: dia(hasta), dias }
}

const redondear = (n: number) => Math.round(n * 10) / 10

function resenasDelTaller(): ResenaTecnico[] {
  return (db.ordenes as OrdenDetalle[])
    .flatMap((o) =>
      o.resena
        ? [
            {
              ...o.resena,
              codigoSeguimiento: o.codigoSeguimiento,
              dispositivo: `${o.dispositivo.marca} ${o.dispositivo.modelo}`,
              clienteNombre: o.clienteNombre,
            },
          ]
        : [],
    )
    .sort((a, b) => new Date(b.fecha).getTime() - new Date(a.fecha).getTime())
}

export const estadisticasRoutes: RouteDef[] = [
  {
    method: 'GET',
    path: '/estadisticas/resumen',
    roles: ['TECNICO'],
    handler: () => {
      const eventos = recalcularAgenda()
      const hoy = new Date()
      const resenas = resenasDelTaller()
      const promedio = resenas.length
        ? redondear(resenas.reduce((s, r) => s + r.calificacion, 0) / resenas.length)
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
  {
    method: 'GET',
    path: '/estadisticas/carga-trabajo',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const v = ventana(ctx.query.periodo, 'SEMANA')
      const horas = new Map<string, number>()
      for (const e of recalcularAgenda()) {
        // Reparte las horas del evento en cada día que toca.
        let cursor = new Date(e.inicio)
        const fin = new Date(e.fin)
        while (cursor < fin) {
          const finDia = new Date(startOfDay(cursor).getTime() + 86_400_000)
          const corte = fin < finDia ? fin : finDia
          const k = dia(cursor)
          horas.set(k, (horas.get(k) ?? 0) + (corte.getTime() - cursor.getTime()) / 3_600_000)
          cursor = corte
        }
      }
      const dias = v.dias.map((fecha) => ({
        fecha,
        ingresadas: db.ordenes.filter((o) => dia(new Date(o.fechaIngreso)) === fecha).length,
        entregadas: db.ordenes.filter(
          (o) => o.fechaEntrega && dia(new Date(o.fechaEntrega)) === fecha,
        ).length,
        horasProgramadas: redondear(horas.get(fecha) ?? 0),
      }))
      const res: CargaTrabajo = {
        periodo: v.periodo,
        desde: v.desde,
        hasta: v.hasta,
        dias,
        totalIngresadas: dias.reduce((s, d) => s + d.ingresadas, 0),
        totalEntregadas: dias.reduce((s, d) => s + d.entregadas, 0),
        totalHorasProgramadas: redondear(dias.reduce((s, d) => s + d.horasProgramadas, 0)),
      }
      return ok(res)
    },
  },
  {
    method: 'GET',
    path: '/estadisticas/proyectos',
    roles: ['TECNICO'],
    handler: () => {
      const porEstado: Record<EstadoOrden, number> = {
        RECIBIDO: 0,
        EN_DIAGNOSTICO: 0,
        ESPERANDO_APROBACION: 0,
        EN_REPARACION: 0,
        REPARADO: 0,
        ENTREGADO: 0,
        CANCELADO: 0,
      }
      for (const o of db.ordenes) porEstado[o.estado]++
      const res: ProyectosEstadistica = {
        noIniciadas: db.ordenes.filter((o) => o.grupo === 'NO_INICIADA').length,
        enProceso: db.ordenes.filter((o) => o.grupo === 'EN_PROCESO').length,
        terminadas: db.ordenes.filter((o) => o.grupo === 'TERMINADA').length,
        canceladas: db.ordenes.filter((o) => o.grupo === 'CANCELADA').length,
        total: db.ordenes.length,
        porEstado,
      }
      return ok(res)
    },
  },
  {
    method: 'GET',
    path: '/estadisticas/satisfaccion',
    roles: ['TECNICO'],
    handler: () => {
      const resenas = resenasDelTaller()
      const res: Satisfaccion = {
        promedio: resenas.length
          ? redondear(resenas.reduce((s, r) => s + r.calificacion, 0) / resenas.length)
          : null,
        total: resenas.length,
        distribucion: [1, 2, 3, 4, 5].map((c) => ({
          calificacion: c,
          cantidad: resenas.filter((r) => r.calificacion === c).length,
        })),
      }
      return ok(res)
    },
  },
  {
    method: 'GET',
    path: '/estadisticas/finanzas',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const v = ventana(ctx.query.periodo, 'MES')
      const pagos = (db.ordenes as OrdenDetalle[]).flatMap((o) => o.pagos ?? [])
      const dias = v.dias.map((fecha) => ({
        fecha,
        ingresos: pagos
          .filter((p) => dia(new Date(p.fecha)) === fecha)
          .reduce((s, p) => s + p.monto, 0),
        gastos: compras
          .filter((c) => dia(new Date(c.fecha)) === fecha)
          .reduce((s, c) => s + c.costoTotal, 0),
      }))
      const totalIngresos = dias.reduce((s, d) => s + d.ingresos, 0)
      const totalGastos = dias.reduce((s, d) => s + d.gastos, 0)
      const res: Finanzas = {
        periodo: v.periodo,
        desde: v.desde,
        hasta: v.hasta,
        dias,
        totalIngresos,
        totalGastos,
        balance: totalIngresos - totalGastos,
      }
      return ok(res)
    },
  },
  {
    method: 'GET',
    path: '/resenas',
    roles: ['TECNICO'],
    handler: () => {
      const todas = resenasDelTaller()
      const res: ResenasResponse = {
        promedio: todas.length
          ? redondear(todas.reduce((s, r) => s + r.calificacion, 0) / todas.length)
          : null,
        total: todas.length,
        resenas: todas.slice(0, 100),
      }
      return ok(res)
    },
  },
]
