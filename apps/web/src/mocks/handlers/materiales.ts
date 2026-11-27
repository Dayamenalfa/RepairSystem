import { db } from '../db'
import { ok, type RouteDef } from '.'
import type { Material, Page } from '@/types'

const sinTildes = (s: string) => s.toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g, '')

export const materialesRoutes: RouteDef[] = [
  {
    method: 'GET',
    path: '/materiales/alertas',
    roles: ['TECNICO'],
    handler: () => ok(db.materiales.filter((m) => m.activo && m.stock <= m.stockMinimo)),
  },
  {
    method: 'GET',
    path: '/materiales',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const q = sinTildes(ctx.query.q ?? '').trim()
      const lista = db.materiales.filter(
        (m) => !q || sinTildes(`${m.nombre} ${m.categoria}`).includes(q),
      )
      const page = Number(ctx.query.page ?? 0)
      const size = Number(ctx.query.size ?? 20)
      const res: Page<Material> = {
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
