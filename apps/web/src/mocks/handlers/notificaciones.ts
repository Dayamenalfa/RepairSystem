import { db } from '../db'
import { HttpError, noContent, ok, type RouteDef } from '.'
import type { Page, Notificacion, PreferenciaNotificacion } from '@/types'
import type { NotificacionSeed } from '../seed'

// Convierte la notificación del seed (que tiene usuarioId) a la respuesta del contrato
function toPublicNotificacion(n: NotificacionSeed): Notificacion {
  return {
    id: n.id,
    tipo: n.tipo,
    titulo: n.titulo,
    mensaje: n.mensaje,
    enlaceInterno: n.enlaceInterno,
    leida: n.leida,
    fecha: n.fecha,
  }
}

// Preferencias de canales por usuario (se pierden al recargar, como el resto de los datos de prueba).
const preferencias = new Map<number, PreferenciaNotificacion[]>()
function preferenciasDe(userId: number): PreferenciaNotificacion[] {
  return (
    preferencias.get(userId) ?? [
      { canal: 'APP', activo: true },
      { canal: 'CORREO', activo: false },
      { canal: 'TELEGRAM', activo: false },
    ]
  )
}

export const notificacionesRoutes: RouteDef[] = [
  {
    method: 'GET',
    path: '/notificaciones',
    roles: ['CLIENTE', 'TECNICO', 'ADMIN'],
    handler: (ctx) => {
      const misNotis = (db.notificaciones as NotificacionSeed[]).filter(
        (n) => n.usuarioId === ctx.user!.id,
      )

      let filtradas = [...misNotis]
      if (ctx.query.soloNoLeidas === 'true') {
        filtradas = filtradas.filter((n) => !n.leida)
      }

      filtradas.sort((a, b) => new Date(b.fecha).getTime() - new Date(a.fecha).getTime())

      const page = Number(ctx.query.page ?? 0)
      const size = Number(ctx.query.size ?? 20)
      const totalElements = filtradas.length

      const content = filtradas.slice(page * size, (page + 1) * size).map(toPublicNotificacion)

      const res: Page<Notificacion> = {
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
    method: 'PATCH',
    path: '/notificaciones/:id/leida',
    roles: ['CLIENTE', 'TECNICO', 'ADMIN'],
    handler: (ctx) => {
      const id = Number(ctx.pathParams.id)
      const noti = (db.notificaciones as NotificacionSeed[]).find(
        (n) => n.id === id && n.usuarioId === ctx.user!.id,
      )
      if (!noti) throw new HttpError(404, 'Notificación no encontrada')
      noti.leida = true
      return ok(toPublicNotificacion(noti))
    },
  },
  {
    method: 'PATCH',
    path: '/notificaciones/leidas',
    roles: ['CLIENTE', 'TECNICO', 'ADMIN'],
    handler: (ctx) => {
      ;(db.notificaciones as NotificacionSeed[]).forEach((n) => {
        if (n.usuarioId === ctx.user!.id) n.leida = true
      })
      return noContent()
    },
  },
  {
    method: 'GET',
    path: '/notificaciones/preferencias',
    roles: ['CLIENTE', 'TECNICO', 'ADMIN'],
    handler: (ctx) => ok(preferenciasDe(ctx.user!.id)),
  },
  {
    method: 'PUT',
    path: '/notificaciones/preferencias',
    roles: ['CLIENTE', 'TECNICO', 'ADMIN'],
    handler: (ctx) => {
      const data = (
        typeof ctx.data === 'string' ? JSON.parse(ctx.data) : ctx.data
      ) as PreferenciaNotificacion[]
      const canales = ['APP', 'CORREO', 'TELEGRAM']
      if (!Array.isArray(data) || data.some((p) => !canales.includes(p.canal)))
        throw new HttpError(400, 'Los canales válidos son APP, CORREO y TELEGRAM')
      preferencias.set(ctx.user!.id, data)
      return ok(data)
    },
  },
]
