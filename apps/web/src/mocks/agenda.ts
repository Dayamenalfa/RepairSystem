import { db } from './db'
import type { DiaLaboral, EventoCalendario, OrdenDetalle, Prioridad } from '@/types'

// Agenda simulada del taller (contrato-api.md, "Reglas de la agenda"):
// las órdenes activas con horas estimadas se atienden una detrás de otra,
// primero la de mayor prioridad y, a igual prioridad, la que ingresó antes.

const ACTIVAS = ['RECIBIDO', 'EN_DIAGNOSTICO', 'ESPERANDO_APROBACION', 'EN_REPARACION']
const PESO: Record<Prioridad, number> = { URGENTE: 0, ALTA: 1, NORMAL: 2, BAJA: 3 }
const DIA_INDEX: Record<DiaLaboral, number> = {
  DOM: 0,
  LUN: 1,
  MAR: 2,
  MIE: 3,
  JUE: 4,
  VIE: 5,
  SAB: 6,
}

function horaDecimal(hhmm: string): number {
  const [h, m] = hhmm.split(':').map(Number)
  return h + (m || 0) / 60
}

function conHora(base: Date, hora: number): Date {
  const d = new Date(base)
  d.setHours(Math.floor(hora), Math.round((hora % 1) * 60), 0, 0)
  return d
}

export function calcularAgenda(ahora = new Date()): EventoCalendario[] {
  const cfg = db.configuracion
  const inicio = horaDecimal(cfg.horaInicio)
  const fin = horaDecimal(cfg.horaFin)
  const laborales = cfg.diasLaborales.map((d) => DIA_INDEX[d])

  const esLaboral = (d: Date) => laborales.includes(d.getDay())
  const siguienteDia = (d: Date) => {
    const n = new Date(d)
    n.setDate(n.getDate() + 1)
    return conHora(n, inicio)
  }
  const normalizar = (d: Date): Date => {
    let c = new Date(d)
    for (let i = 0; i < 14; i++) {
      const h = c.getHours() + c.getMinutes() / 60
      if (!esLaboral(c) || h >= fin) c = siguienteDia(c)
      else if (h < inicio) c = conHora(c, inicio)
      else return c
    }
    return c
  }

  const cola = (db.ordenes as OrdenDetalle[])
    .filter((o) => ACTIVAS.includes(o.estado) && o.horasEstimadas > 0)
    .sort(
      (a, b) =>
        PESO[a.prioridad] - PESO[b.prioridad] ||
        new Date(a.fechaIngreso).getTime() - new Date(b.fechaIngreso).getTime(),
    )

  const eventos: EventoCalendario[] = []
  let cursor = normalizar(ahora)
  for (const o of cola) {
    const comienzo = new Date(cursor)
    let restante = o.horasEstimadas
    while (restante > 0) {
      cursor = normalizar(cursor)
      const h = cursor.getHours() + cursor.getMinutes() / 60
      const usar = Math.min(restante, fin - h)
      cursor = new Date(cursor.getTime() + usar * 3_600_000)
      restante -= usar
    }
    eventos.push({
      ordenId: o.id,
      codigoSeguimiento: o.codigoSeguimiento,
      titulo: `${o.dispositivo.marca} ${o.dispositivo.modelo}`,
      clienteNombre: o.clienteNombre,
      inicio: comienzo.toISOString(),
      fin: cursor.toISOString(),
      prioridad: o.prioridad,
      estado: o.estado,
    })
  }
  return eventos
}

// Guarda la fecha de entrega estimada en cada orden, como hace el servidor real.
export function recalcularAgenda(): EventoCalendario[] {
  const eventos = calcularAgenda()
  for (const o of db.ordenes as OrdenDetalle[]) {
    const ev = eventos.find((e) => e.ordenId === o.id)
    if (ev) o.fechaEntregaEstimada = ev.fin
    else if (ACTIVAS.includes(o.estado)) o.fechaEntregaEstimada = undefined
  }
  return eventos
}
