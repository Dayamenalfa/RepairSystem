import { db, nextId } from '../db'
import { HttpError, created, noContent, ok, type RouteDef } from '.'
import type { Dispositivo } from '@/types'

export const dispositivosRoutes: RouteDef[] = [
  {
    method: 'GET',
    path: '/dispositivos',
    roles: ['CLIENTE', 'TECNICO'],
    handler: (ctx) => {
      if (ctx.user?.rol === 'CLIENTE') {
        const suyos = db.dispositivos.filter((d) => d.clienteId === ctx.user!.id && d.activo)
        return ok(suyos)
      }
      // Técnico requiere ?clienteId=
      if (!ctx.query.clienteId) throw new HttpError(400, 'Falta el parámetro clienteId')
      const delCliente = db.dispositivos.filter(
        (d) => d.clienteId === Number(ctx.query.clienteId) && d.activo,
      )
      return ok(delCliente)
    },
  },
  {
    method: 'POST',
    path: '/dispositivos',
    roles: ['CLIENTE'],
    handler: (ctx) => {
      const data = typeof ctx.data === 'string' ? JSON.parse(ctx.data) : ctx.data
      const nuevo: Dispositivo = {
        id: nextId(db.dispositivos),
        clienteId: ctx.user!.id,
        tipo: data.tipo,
        marca: data.marca,
        modelo: data.modelo,
        serial: data.serial || undefined,
        descripcion: data.descripcion || undefined,
        activo: true,
      }
      db.dispositivos.push(nuevo)
      return created(nuevo)
    },
  },
  {
    method: 'PUT',
    path: '/dispositivos/:id',
    roles: ['CLIENTE'],
    handler: (ctx) => {
      const id = Number(ctx.pathParams.id)
      const disp = db.dispositivos.find((d) => d.id === id && d.clienteId === ctx.user!.id)
      if (!disp) throw new HttpError(404, 'Dispositivo no encontrado')
      const data = typeof ctx.data === 'string' ? JSON.parse(ctx.data) : ctx.data
      disp.tipo = data.tipo
      disp.marca = data.marca
      disp.modelo = data.modelo
      disp.serial = data.serial || undefined
      disp.descripcion = data.descripcion || undefined
      return ok(disp)
    },
  },
  {
    method: 'DELETE',
    path: '/dispositivos/:id',
    roles: ['CLIENTE'],
    handler: (ctx) => {
      const id = Number(ctx.pathParams.id)
      const disp = db.dispositivos.find((d) => d.id === id && d.clienteId === ctx.user!.id)
      if (!disp) throw new HttpError(404, 'Dispositivo no encontrado')

      const tieneOrdenes = db.ordenes.some((o) => o.dispositivo.id === id)
      if (tieneOrdenes)
        throw new HttpError(409, 'No se puede eliminar un dispositivo que tiene reparaciones')

      disp.activo = false
      return noContent()
    },
  },
]
