import { db } from '../db'
import { HttpError, ok, type RouteDef } from '.'
import type { ConfiguracionTaller, DiaLaboral } from '@/types'

const DIAS: DiaLaboral[] = ['LUN', 'MAR', 'MIE', 'JUE', 'VIE', 'SAB', 'DOM']
const HORA = /^([01]\d|2[0-3]):[0-5]\d$/
const TEL = /^\+?\d{10,15}$/

function body<T>(data: unknown): T {
  return (typeof data === 'string' ? JSON.parse(data) : data) as T
}

const minutos = (h: string) => Number(h.slice(0, 2)) * 60 + Number(h.slice(3, 5))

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
  {
    method: 'PUT',
    path: '/taller/configuracion',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const d = body<ConfiguracionTaller>(ctx.data)
      if (!(Number(d.tarifaHora) >= 0)) throw new HttpError(400, 'La tarifa no puede ser negativa')
      if (!(Number(d.margenPorcentaje) >= 0))
        throw new HttpError(400, 'El margen no puede ser negativo')
      if (!HORA.test(d.horaInicio) || !HORA.test(d.horaFin))
        throw new HttpError(400, 'Las horas deben tener el formato HH:mm')
      if (minutos(d.horaInicio) >= minutos(d.horaFin))
        throw new HttpError(400, 'La hora de inicio debe ser anterior a la hora de fin')
      if (!(d.horasPorDia > 0) || d.horasPorDia * 60 > minutos(d.horaFin) - minutos(d.horaInicio))
        throw new HttpError(400, 'Las horas por día no caben en la jornada')
      if (!d.diasLaborales?.length || d.diasLaborales.some((x) => !DIAS.includes(x)))
        throw new HttpError(400, 'Elige al menos un día laboral válido')
      for (const t of [d.telefonoWhatsapp, d.mensajeriaWhatsapp]) {
        if (t && !TEL.test(t))
          throw new HttpError(400, 'Los teléfonos admiten de 10 a 15 dígitos (con + opcional)')
      }
      if (!(d.garantiaDiasPorDefecto >= 0))
        throw new HttpError(400, 'La garantía no puede ser negativa')
      db.configuracion = { ...d }
      return ok(db.configuracion)
    },
  },
]
