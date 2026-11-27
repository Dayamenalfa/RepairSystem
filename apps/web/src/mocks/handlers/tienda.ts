import { db, nextId } from '../db'
import { HttpError, created, noContent, ok, type RouteDef } from '.'
import type { CategoriaTienda, EnlaceTienda, EnlaceTiendaRequest, MarcaTienda } from '@/types'

const CATEGORIAS: CategoriaTienda[] = [
  'CONTROLES',
  'CABLES',
  'CABEZALES',
  'KITS_LIMPIEZA',
  'PANTALLAS',
  'BATERIAS',
  'OTROS',
]

function body<T>(data: unknown): T {
  return (typeof data === 'string' ? JSON.parse(data) : data) as T
}

function limpiar(d: EnlaceTiendaRequest): Omit<EnlaceTienda, 'id'> {
  if (!d.marca?.trim()) throw new HttpError(400, 'La marca es obligatoria')
  if (!d.nombre?.trim()) throw new HttpError(400, 'El nombre es obligatorio')
  if (!d.tienda?.trim()) throw new HttpError(400, 'La tienda es obligatoria')
  if (!CATEGORIAS.includes(d.categoria)) throw new HttpError(400, 'Categoría no válida')
  const url = d.url?.trim() ?? ''
  if (!/^https?:\/\/\S+$/.test(url))
    throw new HttpError(400, 'El enlace debe empezar por http:// o https:// y no llevar espacios')
  return {
    marca: d.marca.trim(),
    modelo: d.modelo?.trim() || undefined,
    categoria: d.categoria,
    nombre: d.nombre.trim(),
    url,
    tienda: d.tienda.trim(),
  }
}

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
  {
    method: 'POST',
    path: '/tienda/enlaces',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const nuevo: EnlaceTienda = {
        id: nextId(db.enlacesTienda),
        ...limpiar(body<EnlaceTiendaRequest>(ctx.data)),
      }
      db.enlacesTienda.push(nuevo)
      return created(nuevo)
    },
  },
  {
    method: 'PUT',
    path: '/tienda/enlaces/:id',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const e = db.enlacesTienda.find((x) => x.id === Number(ctx.pathParams.id))
      if (!e) throw new HttpError(404, 'Enlace no encontrado')
      Object.assign(e, limpiar(body<EnlaceTiendaRequest>(ctx.data)))
      return ok(e)
    },
  },
  {
    method: 'DELETE',
    path: '/tienda/enlaces/:id',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const i = db.enlacesTienda.findIndex((x) => x.id === Number(ctx.pathParams.id))
      if (i < 0) throw new HttpError(404, 'Enlace no encontrado')
      db.enlacesTienda.splice(i, 1)
      return noContent()
    },
  },
]
