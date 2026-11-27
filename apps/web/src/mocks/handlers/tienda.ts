import { db } from '../db'
import { ok, type RouteDef } from '.'
import type { EnlaceTienda, MarcaTienda } from '@/types'

const norm = (s: string) => s.toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g, '').trim()

export const tiendaRoutes: RouteDef[] = [
  {
    method: 'GET',
    path: '/tienda/marcas',
    roles: ['CLIENTE', 'TECNICO'],
    handler: () => {
      const conteo = new Map<string, MarcaTienda>()
      for (const e of db.enlacesTienda) {
        const clave = norm(e.marca)
        const previo = conteo.get(clave)
        if (previo) previo.cantidad++
        else conteo.set(clave, { marca: e.marca, cantidad: 1 })
      }
      return ok([...conteo.values()].sort((a, b) => a.marca.localeCompare(b.marca)))
    },
  },
  {
    method: 'GET',
    path: '/tienda/enlaces',
    roles: ['CLIENTE', 'TECNICO'],
    handler: (ctx) => {
      const { marca, modelo, categoria, q } = ctx.query
      const lista: EnlaceTienda[] = db.enlacesTienda
        .filter((e) => !marca || norm(e.marca) === norm(marca))
        // El modelo trae los enlaces de ese modelo y los generales de la marca.
        .filter((e) => !modelo || !e.modelo || norm(e.modelo) === norm(modelo))
        .filter((e) => !categoria || e.categoria === categoria)
        .filter(
          (e) =>
            !q || norm(`${e.nombre} ${e.marca} ${e.modelo ?? ''} ${e.tienda}`).includes(norm(q)),
        )
        .sort((a, b) => a.marca.localeCompare(b.marca) || a.nombre.localeCompare(b.nombre))
      return ok(lista)
    },
  },
]
