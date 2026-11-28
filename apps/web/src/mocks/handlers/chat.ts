import { db, nextId } from '../db'
import { HttpError, created, noContent, ok, type RouteDef } from '.'
import type { Conversacion, Mensaje, Page } from '@/types'
import type { SeedUsuario } from '../seed'

function body<T>(data: unknown): T {
  return (typeof data === 'string' ? JSON.parse(data) : data) as T
}

function recortar(t: string) {
  return t.length > 100 ? `${t.slice(0, 99)}…` : t
}

// Resumen de la conversación según quién consulta: noLeidos = lo que le falta leer.
function vista(c: Conversacion, rol: 'CLIENTE' | 'TECNICO'): Conversacion {
  const otros = rol === 'CLIENTE' ? 'TECNICO' : 'CLIENTE'
  const msgs = db.mensajes.filter((m) => m.conversacionId === c.id)
  const ultimo = [...msgs].sort((a, b) => +new Date(b.fecha) - +new Date(a.fecha))[0]
  return {
    ...c,
    ultimoMensaje: ultimo ? recortar(ultimo.texto) : undefined,
    fecha: ultimo?.fecha,
    noLeidos: msgs.filter((m) => m.remitenteRol === otros && !m.leido).length,
  }
}

function conversacionDeCliente(cliente: SeedUsuario): Conversacion {
  let c = db.conversaciones.find((x) => x.clienteId === cliente.id)
  if (!c) {
    c = {
      id: nextId(db.conversaciones),
      clienteId: cliente.id,
      clienteNombre: `${cliente.nombres} ${cliente.apellidos}`,
      noLeidos: 0,
    }
    db.conversaciones.push(c)
  }
  return c
}

function accesible(id: number, user: SeedUsuario): Conversacion {
  const c = db.conversaciones.find((x) => x.id === id)
  if (!c || (user.rol === 'CLIENTE' && c.clienteId !== user.id))
    throw new HttpError(404, 'Conversación no encontrada')
  return c
}

export const chatRoutes: RouteDef[] = [
  {
    method: 'GET',
    path: '/chat/conversaciones',
    roles: ['CLIENTE', 'TECNICO'],
    handler: (ctx) => {
      const user = ctx.user!
      if (user.rol === 'CLIENTE') {
        if (!db.usuarios.some((u) => u.rol === 'TECNICO' && u.estado === 'ACTIVO'))
          throw new HttpError(404, 'El taller aún no tiene un técnico aprobado')
        return ok([vista(conversacionDeCliente(user), 'CLIENTE')])
      }
      const lista = db.conversaciones.map((c) => vista(c, 'TECNICO'))
      lista.sort((a, b) => {
        if (!a.fecha) return 1
        if (!b.fecha) return -1
        return +new Date(b.fecha) - +new Date(a.fecha)
      })
      return ok(lista)
    },
  },
  {
    method: 'POST',
    path: '/chat/conversaciones',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const { clienteId } = body<{ clienteId: number }>(ctx.data)
      const cliente = db.usuarios.find((u) => u.id === clienteId && u.rol === 'CLIENTE')
      if (!cliente) throw new HttpError(404, 'Cliente no encontrado')
      return ok(vista(conversacionDeCliente(cliente), 'TECNICO'))
    },
  },
  {
    method: 'GET',
    path: '/chat/conversaciones/:id/mensajes',
    roles: ['CLIENTE', 'TECNICO'],
    handler: (ctx) => {
      const c = accesible(Number(ctx.pathParams.id), ctx.user!)
      const lista = db.mensajes
        .filter((m) => m.conversacionId === c.id)
        .sort((a, b) => +new Date(b.fecha) - +new Date(a.fecha))
      const page = Number(ctx.query.page ?? 0)
      const size = Math.min(Number(ctx.query.size ?? 20), 100)
      const res: Page<Mensaje> = {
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
    path: '/chat/conversaciones/:id/mensajes',
    roles: ['CLIENTE', 'TECNICO'],
    handler: (ctx) => {
      const user = ctx.user!
      const c = accesible(Number(ctx.pathParams.id), user)
      const texto = body<{ texto: string }>(ctx.data).texto?.trim()
      if (!texto) throw new HttpError(400, 'Escribe un mensaje')
      if (texto.length > 2000) throw new HttpError(400, 'El mensaje admite máximo 2000 caracteres')
      const otraPersona = user.rol === 'CLIENTE' ? 'TECNICO' : 'CLIENTE'
      const yaAvisado = db.mensajes.some(
        (m) => m.conversacionId === c.id && m.remitenteRol === user.rol && !m.leido,
      )
      const mensaje: Mensaje = {
        id: nextId(db.mensajes),
        conversacionId: c.id,
        remitenteRol: user.rol as 'CLIENTE' | 'TECNICO',
        texto,
        fecha: new Date().toISOString(),
        leido: false,
      }
      db.mensajes.push(mensaje)
      if (!yaAvisado) {
        const destino =
          otraPersona === 'CLIENTE'
            ? c.clienteId
            : db.usuarios.find((u) => u.rol === 'TECNICO' && u.estado === 'ACTIVO')?.id
        if (destino) {
          db.notificaciones.push({
            id: nextId(db.notificaciones),
            usuarioId: destino,
            tipo: 'MENSAJE_NUEVO',
            titulo: 'Mensaje nuevo',
            mensaje: `${user.nombres} te escribió en el chat.`,
            enlaceInterno: otraPersona === 'CLIENTE' ? '/cliente/chat' : '/taller/chat',
            leida: false,
            fecha: mensaje.fecha,
          })
        }
      }
      return created(mensaje)
    },
  },
  {
    method: 'PATCH',
    path: '/chat/conversaciones/:id/leido',
    roles: ['CLIENTE', 'TECNICO'],
    handler: (ctx) => {
      const user = ctx.user!
      const c = accesible(Number(ctx.pathParams.id), user)
      const otros = user.rol === 'CLIENTE' ? 'TECNICO' : 'CLIENTE'
      for (const m of db.mensajes)
        if (m.conversacionId === c.id && m.remitenteRol === otros) m.leido = true
      return noContent()
    },
  },
]
