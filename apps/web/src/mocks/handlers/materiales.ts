import { db, nextId } from '../db'
import { HttpError, created, ok, type RouteDef } from '.'
import type { CompraMaterial, CompraRequest, Material, MaterialRequest, Page } from '@/types'

const sinTildes = (s: string) => s.toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g, '')

// Historial de compras del taller (alimenta los gastos de Estadísticas). Se reinicia al recargar.
const haceDias = (n: number) => new Date(Date.now() - n * 86_400_000).toISOString()
export const compras: CompraMaterial[] = [
  { id: 9001, materialId: 1, cantidad: 2, costoTotal: 960000, fecha: haceDias(21) },
  { id: 9002, materialId: 3, cantidad: 3, costoTotal: 240000, fecha: haceDias(14) },
  { id: 9003, materialId: 2, cantidad: 4, costoTotal: 480000, fecha: haceDias(6) },
  { id: 9004, materialId: 5, cantidad: 2, costoTotal: 320000, fecha: haceDias(2) },
]

function body<T>(data: unknown): T {
  return (typeof data === 'string' ? JSON.parse(data) : data) as T
}

function validar(d: MaterialRequest) {
  if (!d.nombre?.trim()) throw new HttpError(400, 'El nombre es obligatorio')
  if (!d.categoria?.trim()) throw new HttpError(400, 'La categoría es obligatoria')
  if (!(d.costoUnitario >= 0)) throw new HttpError(400, 'El costo unitario no puede ser negativo')
  if (!(d.stockMinimo >= 0)) throw new HttpError(400, 'El stock mínimo no puede ser negativo')
  if (d.stock !== undefined && d.stock < 0)
    throw new HttpError(400, 'El stock no puede ser negativo')
}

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
  {
    method: 'POST',
    path: '/materiales',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const d = body<MaterialRequest>(ctx.data)
      validar(d)
      const nuevo: Material = {
        id: nextId(db.materiales),
        nombre: d.nombre.trim(),
        categoria: d.categoria.trim(),
        unidad: d.unidad?.trim() || 'unidad',
        costoUnitario: d.costoUnitario,
        stock: d.stock ?? 0,
        stockMinimo: d.stockMinimo,
        activo: d.activo ?? true,
      }
      db.materiales.push(nuevo)
      return created(nuevo)
    },
  },
  {
    method: 'PUT',
    path: '/materiales/:id',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const m = db.materiales.find((x) => x.id === Number(ctx.pathParams.id))
      if (!m) throw new HttpError(404, 'Material no encontrado')
      const d = body<MaterialRequest>(ctx.data)
      validar(d)
      // El stock solo cambia con compras y con el uso en órdenes.
      m.nombre = d.nombre.trim()
      m.categoria = d.categoria.trim()
      m.unidad = d.unidad?.trim() || m.unidad
      m.costoUnitario = d.costoUnitario
      m.stockMinimo = d.stockMinimo
      if (d.activo !== undefined) m.activo = d.activo
      return ok(m)
    },
  },
  {
    method: 'POST',
    path: '/materiales/:id/compras',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const m = db.materiales.find((x) => x.id === Number(ctx.pathParams.id))
      if (!m) throw new HttpError(404, 'Material no encontrado')
      const d = body<CompraRequest>(ctx.data)
      if (!(d.cantidad > 0)) throw new HttpError(400, 'La cantidad debe ser mayor que 0')
      if (!(d.costoTotal > 0)) throw new HttpError(400, 'El costo total debe ser mayor que 0')
      m.stock += d.cantidad
      m.costoUnitario = Math.round((d.costoTotal / d.cantidad) * 100) / 100
      const compra: CompraMaterial = {
        id: Date.now() % 1_000_000,
        materialId: m.id,
        cantidad: d.cantidad,
        costoTotal: d.costoTotal,
        fecha: new Date().toISOString(),
      }
      compras.push(compra)
      return created(compra)
    },
  },
]
