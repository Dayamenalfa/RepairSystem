import { db } from '../db'
import { ok, type RouteDef } from '.'
import type { ClienteResumen, Page } from '@/types'

const sinTildes = (s: string) => s.toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g, '')

export const clientesRoutes: RouteDef[] = [
  {
    method: 'GET',
    path: '/clientes',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const q = sinTildes(ctx.query.q ?? '').trim()
      const lista: ClienteResumen[] = db.usuarios
        .filter((u) => u.rol === 'CLIENTE' && u.estado === 'ACTIVO')
        .map((u) => ({
          id: u.id,
          nombres: u.nombres,
          apellidos: u.apellidos,
          documento: u.documento ?? '',
          telefono: u.telefono ?? '',
          email: u.email,
        }))
        .filter(
          (c) =>
            !q || sinTildes(`${c.nombres} ${c.apellidos} ${c.documento} ${c.email}`).includes(q),
        )
      const page = Number(ctx.query.page ?? 0)
      const size = Number(ctx.query.size ?? 20)
      const res: Page<ClienteResumen> = {
        content: lista.slice(page * size, (page + 1) * size),
        page,
        size,
        totalElements: lista.length,
        totalPages: Math.ceil(lista.length / size),
      }
      return ok(res)
    },
  },
]
