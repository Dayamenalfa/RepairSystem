import { db, nextId } from '../db'
import { HttpError, created, noContent, ok, type RouteDef } from '.'
import type { ServicioCatalogo, ServicioRequest } from '@/types'

function body<T>(data: unknown): T {
  return (typeof data === 'string' ? JSON.parse(data) : data) as T
}

function armar(id: number, d: ServicioRequest, activo: boolean): ServicioCatalogo {
  if (!d.marca?.trim()) throw new HttpError(400, 'La marca es obligatoria')
  if (!d.problema?.trim()) throw new HttpError(400, 'El problema es obligatorio')
  if (!d.tipoDispositivo) throw new HttpError(400, 'El tipo de equipo es obligatorio')
  if (!(d.horasEstimadas > 0))
    throw new HttpError(400, 'Las horas estimadas deben ser mayores que 0')
  const ids = (d.materiales ?? []).map((m) => m.materialId)
  if (new Set(ids).size !== ids.length) throw new HttpError(400, 'Hay materiales repetidos')
  const materiales = (d.materiales ?? []).map((m) => {
    const mat = db.materiales.find((x) => x.id === m.materialId)
    if (!mat) throw new HttpError(400, 'Un material del servicio no existe')
    if (!(m.cantidad > 0))
      throw new HttpError(400, 'La cantidad de cada material debe ser mayor que 0')
    return {
      materialId: mat.id,
      nombre: mat.nombre,
      cantidad: m.cantidad,
      costoUnitario: mat.costoUnitario,
    }
  })
  return {
    id,
    tipoDispositivo: d.tipoDispositivo,
    marca: d.marca.trim(),
    modelo: d.modelo?.trim() || undefined,
    problema: d.problema.trim(),
    horasEstimadas: d.horasEstimadas,
    materiales,
    costoMateriales: materiales.reduce((s, m) => s + m.cantidad * m.costoUnitario, 0),
    activo,
  }
}

export const serviciosRoutes: RouteDef[] = [
  {
    method: 'GET',
    path: '/servicios',
    roles: ['TECNICO'],
    handler: (ctx) =>
      ok(db.servicios.filter((s) => ctx.query.incluirInactivos === 'true' || s.activo)),
  },
  {
    method: 'POST',
    path: '/servicios',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const d = body<ServicioRequest>(ctx.data)
      const nuevo = armar(nextId(db.servicios), d, d.activo ?? true)
      db.servicios.push(nuevo)
      return created(nuevo)
    },
  },
  {
    method: 'PUT',
    path: '/servicios/:id',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const i = db.servicios.findIndex((s) => s.id === Number(ctx.pathParams.id))
      if (i < 0) throw new HttpError(404, 'Servicio no encontrado')
      const d = body<ServicioRequest>(ctx.data)
      db.servicios[i] = armar(db.servicios[i].id, d, d.activo ?? db.servicios[i].activo)
      return ok(db.servicios[i])
    },
  },
  {
    method: 'DELETE',
    path: '/servicios/:id',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const s = db.servicios.find((x) => x.id === Number(ctx.pathParams.id))
      if (!s) throw new HttpError(404, 'Servicio no encontrado')
      s.activo = false // no se borra: las cotizaciones ya hechas lo referencian
      return noContent()
    },
  },
]
