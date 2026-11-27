import { db, nextId } from '../db'
import { HttpError, created, noContent, ok, type RouteDef } from '.'
import type { Noticia, NoticiaRequest, TipoNoticia } from '@/types'

const TIPOS: TipoNoticia[] = ['PROMOCION', 'NOVEDAD', 'AVISO', 'CONSEJO']

function body<T>(data: unknown): T {
  return (typeof data === 'string' ? JSON.parse(data) : data) as T
}

// Una noticia es vigente si ya se publicó y su fecha de vencimiento no pasó.
function esVigente(n: Noticia) {
  const ahora = Date.now()
  return (
    new Date(n.publicadaDesde).getTime() <= ahora &&
    (!n.vigenteHasta || new Date(n.vigenteHasta).getTime() >= ahora)
  )
}

function limpiar(d: NoticiaRequest) {
  const titulo = d.titulo?.trim() ?? ''
  if (titulo.length < 3 || titulo.length > 150)
    throw new HttpError(400, 'El título debe tener entre 3 y 150 caracteres')
  const texto = d.texto?.trim() ?? ''
  if (!texto) throw new HttpError(400, 'El texto es obligatorio')
  if (texto.length > 1000) throw new HttpError(400, 'El texto admite máximo 1000 caracteres')
  if (d.tipo && !TIPOS.includes(d.tipo)) throw new HttpError(400, 'Tipo de noticia no válido')
  const enlace = d.enlace?.trim() || undefined
  const imagenUrl = d.imagenUrl?.trim() || undefined
  for (const u of [enlace, imagenUrl]) {
    if (u && !/^https?:\/\//.test(u))
      throw new HttpError(400, 'Los enlaces deben empezar por http:// o https://')
  }
  if (d.vigenteHasta && new Date(d.vigenteHasta).getTime() <= Date.now())
    throw new HttpError(400, 'La fecha de vencimiento debe ser futura')
  return {
    titulo,
    texto,
    tipo: d.tipo,
    enlace,
    imagenUrl,
    vigenteHasta: d.vigenteHasta || undefined,
  }
}

export const noticiasRoutes: RouteDef[] = [
  {
    method: 'GET',
    path: '/noticias',
    roles: ['CLIENTE', 'TECNICO'],
    handler: (ctx) => {
      for (const n of db.noticias) n.vigente = esVigente(n)
      const ordenadas = [...db.noticias].sort(
        (a, b) => new Date(b.publicadaDesde).getTime() - new Date(a.publicadaDesde).getTime(),
      )
      if (ctx.user?.rol === 'CLIENTE') return ok(ordenadas.filter((n) => n.vigente).slice(0, 50))
      // El técnico ve todas las que no ha borrado; para él `nueva` siempre es false.
      return ok(ordenadas.slice(0, 100).map((n) => ({ ...n, nueva: false })))
    },
  },
  {
    method: 'POST',
    path: '/noticias',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const d = limpiar(body<NoticiaRequest>(ctx.data))
      const ahora = new Date().toISOString()
      const nueva: Noticia = {
        id: nextId(db.noticias),
        ...d,
        tipo: d.tipo ?? 'NOVEDAD',
        publicadaDesde: ahora,
        vigente: true,
        nueva: true,
      }
      db.noticias.push(nueva)
      // Todos los clientes activos reciben una notificación.
      for (const u of db.usuarios.filter((x) => x.rol === 'CLIENTE' && x.estado === 'ACTIVO')) {
        db.notificaciones.push({
          id: nextId(db.notificaciones),
          usuarioId: u.id,
          tipo: 'NOTICIA',
          titulo: 'Noticia nueva',
          mensaje: nueva.titulo,
          enlaceInterno: '/cliente/inicio',
          leida: false,
          fecha: ahora,
        })
      }
      return created({ ...nueva, nueva: false })
    },
  },
  {
    method: 'PUT',
    path: '/noticias/:id',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const n = db.noticias.find((x) => x.id === Number(ctx.pathParams.id))
      if (!n) throw new HttpError(404, 'Noticia no encontrada')
      const d = limpiar(body<NoticiaRequest>(ctx.data))
      Object.assign(n, { ...d, tipo: d.tipo ?? n.tipo })
      n.vigente = esVigente(n)
      return ok({ ...n, nueva: false })
    },
  },
  {
    method: 'DELETE',
    path: '/noticias/:id',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const i = db.noticias.findIndex((x) => x.id === Number(ctx.pathParams.id))
      if (i < 0) throw new HttpError(404, 'Noticia no encontrada')
      db.noticias.splice(i, 1)
      return noContent()
    },
  },
  {
    method: 'PATCH',
    path: '/noticias/:id/vista',
    roles: ['CLIENTE'],
    handler: (ctx) => {
      const noticia = db.noticias.find((n) => n.id === Number(ctx.pathParams.id))
      if (!noticia || !esVigente(noticia)) throw new HttpError(404, 'Noticia no encontrada')
      noticia.nueva = false
      return noContent()
    },
  },
  {
    method: 'PATCH',
    path: '/noticias/vistas',
    roles: ['CLIENTE'],
    handler: () => {
      db.noticias.forEach((n) => {
        if (esVigente(n)) n.nueva = false
      })
      return noContent()
    },
  },
]
