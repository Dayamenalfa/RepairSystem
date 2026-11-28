import { db } from '../db'
import { HttpError, ok, type RouteDef } from '.'
import type { Page, TecnicoPendiente, Verificacion } from '@/types'
import type { SeedUsuario } from '../seed'

function aTecnico(u: SeedUsuario): TecnicoPendiente {
  return {
    id: u.id,
    nombres: u.nombres,
    apellidos: u.apellidos,
    email: u.email,
    nombreTaller: u.nombreTaller ?? '',
    verificacion: u.verificacion ?? 'PENDIENTE',
    motivoRechazo: u.motivoRechazo,
    certificadoUrl: `/api/admin/tecnicos/${u.id}/certificado`,
    fechaCarga: u.fechaCarga ?? '2026-11-01T09:00:00-05:00',
  }
}

function buscar(id: number): SeedUsuario {
  const u = db.usuarios.find((x) => x.id === id && x.rol === 'TECNICO')
  if (!u) throw new HttpError(404, 'Técnico no encontrado')
  return u
}

const CERTIFICADO_DE_PRUEBA =
  '<svg xmlns="http://www.w3.org/2000/svg" width="600" height="400"><rect width="600" height="400" fill="#F1F1F1"/><text x="300" y="200" text-anchor="middle" font-family="sans-serif" font-size="22" fill="#262626">Certificado de ejemplo (datos de prueba)</text></svg>'

export const adminRoutes: RouteDef[] = [
  {
    method: 'GET',
    path: '/admin/tecnicos',
    roles: ['ADMIN'],
    handler: (ctx) => {
      let lista = db.usuarios.filter((u) => u.rol === 'TECNICO')
      const filtro = ctx.query.verificacion as Verificacion | undefined
      if (filtro) lista = lista.filter((u) => (u.verificacion ?? 'PENDIENTE') === filtro)
      const items = lista
        .map(aTecnico)
        .sort((a, b) => new Date(b.fechaCarga).getTime() - new Date(a.fechaCarga).getTime())
      const page = Number(ctx.query.page ?? 0)
      const size = Number(ctx.query.size ?? 20)
      const res: Page<TecnicoPendiente> = {
        content: items.slice(page * size, (page + 1) * size),
        page,
        size,
        totalElements: items.length,
        totalPages: Math.ceil(items.length / size),
      }
      return ok(res)
    },
  },
  {
    method: 'PATCH',
    path: '/admin/tecnicos/:id/verificacion',
    roles: ['ADMIN'],
    handler: (ctx) => {
      const u = buscar(Number(ctx.pathParams.id))
      const data = (typeof ctx.data === 'string' ? JSON.parse(ctx.data) : ctx.data) as {
        decision: Verificacion
        motivo?: string
      }
      if (data.decision !== 'APROBADO' && data.decision !== 'RECHAZADO')
        throw new HttpError(400, 'La decisión debe ser APROBADO o RECHAZADO')
      if (data.decision === 'RECHAZADO' && !data.motivo?.trim())
        throw new HttpError(400, 'Debes indicar el motivo del rechazo')
      u.verificacion = data.decision
      u.estado = data.decision === 'APROBADO' ? 'ACTIVO' : 'RECHAZADO'
      u.motivoRechazo = data.decision === 'RECHAZADO' ? data.motivo!.trim() : undefined
      return ok(aTecnico(u))
    },
  },
  {
    method: 'GET',
    path: '/admin/tecnicos/:id/certificado',
    roles: ['ADMIN'],
    handler: (ctx) => {
      buscar(Number(ctx.pathParams.id))
      return ok(new Blob([CERTIFICADO_DE_PRUEBA], { type: 'image/svg+xml' }))
    },
  },
]
