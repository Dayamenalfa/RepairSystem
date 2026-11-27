import { db, nextId } from '../db'
import { HttpError, created, ok, type RouteDef } from '.'
import type { Page, Resena } from '@/types'

export const ordenesRoutes: RouteDef[] = [
  {
    method: 'GET',
    path: '/ordenes',
    roles: ['CLIENTE', 'TECNICO'],
    handler: (ctx) => {
      let lista = [...db.ordenes]
      if (ctx.user?.rol === 'CLIENTE') {
        lista = lista.filter((o) => o.dispositivo.clienteId === ctx.user!.id)
      }
      if (ctx.query.grupo) lista = lista.filter((o) => o.grupo === ctx.query.grupo)
      if (ctx.query.estado) lista = lista.filter((o) => o.estado === ctx.query.estado)

      const page = Number(ctx.query.page ?? 0)
      const size = Number(ctx.query.size ?? 20)
      const totalElements = lista.length
      const content = lista.slice(page * size, (page + 1) * size)

      const res: Page<unknown> = {
        content,
        page,
        size,
        totalElements,
        totalPages: Math.ceil(totalElements / size),
      }
      return ok(res)
    },
  },
  {
    method: 'GET',
    path: '/ordenes/:id',
    roles: ['CLIENTE', 'TECNICO'],
    handler: (ctx) => {
      const id = Number(ctx.pathParams.id)
      const orden = db.ordenes.find((o) => o.id === id)
      if (!orden) throw new HttpError(404, 'Orden no encontrada')
      if (ctx.user?.rol === 'CLIENTE' && orden.dispositivo.clienteId !== ctx.user.id) {
        throw new HttpError(404, 'Orden no encontrada')
      }
      // El contrato exige que resena venga null si no existe
      return ok({ ...orden, resena: orden.resena ?? null })
    },
  },
  {
    method: 'POST',
    path: '/ordenes/:id/resena',
    roles: ['CLIENTE'],
    handler: (ctx) => {
      const id = Number(ctx.pathParams.id)
      const orden = db.ordenes.find((o) => o.id === id)
      if (!orden) throw new HttpError(404, 'Orden no encontrada')
      if (orden.dispositivo.clienteId !== ctx.user!.id)
        throw new HttpError(404, 'Orden no encontrada')
      if (orden.estado !== 'ENTREGADO') throw new HttpError(409, 'La orden no está entregada')
      if (orden.resena) throw new HttpError(409, 'La orden ya tiene una reseña')

      const data = typeof ctx.data === 'string' ? JSON.parse(ctx.data) : ctx.data
      const nueva: Resena = {
        id: nextId(db.ordenes.map((o) => o.resena).filter(Boolean) as Resena[]),
        ordenId: id,
        calificacion: data.calificacion,
        comentario: data.comentario || undefined,
        fecha: new Date().toISOString(),
      }
      orden.resena = nueva
      return created(nueva)
    },
  },
]
