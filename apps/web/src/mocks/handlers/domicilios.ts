import { db, nextId } from '../db'
import { HttpError, created, ok, type RouteDef } from '.'
import type { EstadoDomicilio, Page, SolicitudDomicilio } from '@/types'

function body<T>(data: unknown): T {
  return (typeof data === 'string' ? JSON.parse(data) : data) as T
}

const TELEFONO_MENSAJERIA = () =>
  db.configuracion.mensajeriaWhatsapp || db.configuracion.telefonoWhatsapp || ''

export const domiciliosRoutes: RouteDef[] = [
  {
    method: 'GET',
    path: '/domicilios',
    roles: ['CLIENTE', 'TECNICO'],
    handler: (ctx) => {
      let lista = [...db.domicilios]
      if (ctx.user?.rol === 'CLIENTE') {
        const nombre = `${ctx.user.nombres} ${ctx.user.apellidos}`
        lista = lista.filter((d) => d.clienteNombre === nombre)
      }
      if (ctx.query.estado) lista = lista.filter((d) => d.estado === ctx.query.estado)
      lista.sort(
        (a, b) => new Date(b.fechaCreacion).getTime() - new Date(a.fechaCreacion).getTime(),
      )
      const page = Number(ctx.query.page ?? 0)
      const size = Number(ctx.query.size ?? 20)
      const res: Page<SolicitudDomicilio> = {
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
    path: '/domicilios',
    roles: ['CLIENTE'],
    handler: (ctx) => {
      const user = ctx.user!
      const data = body<{
        tipo: 'RECOGIDA' | 'ENTREGA'
        ordenId?: number
        direccion: string
        barrio?: string
        referencias?: string
        ventanaHoraria?: string
        fechaPreferida?: string
      }>(ctx.data)
      if (!data.direccion?.trim()) throw new HttpError(400, 'Indica la dirección')
      if (data.fechaPreferida && data.fechaPreferida < new Date().toISOString().slice(0, 10))
        throw new HttpError(400, 'La fecha preferida no puede ser anterior a hoy')

      let codigo: string | undefined
      let equipo = 'equipo por recoger'
      if (data.ordenId) {
        const orden = db.ordenes.find(
          (o) => o.id === data.ordenId && o.dispositivo.clienteId === user.id,
        )
        if (!orden) throw new HttpError(404, 'Orden no encontrada')
        if (data.tipo === 'ENTREGA' && orden.estado !== 'REPARADO')
          throw new HttpError(409, 'Solo se puede pedir la entrega de una orden reparada')
        if (data.tipo === 'RECOGIDA' && orden.estado !== 'RECIBIDO')
          throw new HttpError(409, 'La recogida solo aplica a órdenes recién recibidas')
        const duplicada = db.domicilios.some(
          (d) =>
            d.ordenId === orden.id &&
            d.tipo === data.tipo &&
            (d.estado === 'PENDIENTE' || d.estado === 'CONFIRMADA'),
        )
        if (duplicada)
          throw new HttpError(409, 'Ya hay una solicitud activa de este tipo para la orden')
        codigo = orden.codigoSeguimiento
        equipo = `${orden.dispositivo.marca} ${orden.dispositivo.modelo}`
      } else if (data.tipo === 'ENTREGA') {
        throw new HttpError(400, 'La entrega necesita una orden')
      }

      const numero = TELEFONO_MENSAJERIA()
      if (!numero) throw new HttpError(409, 'El taller aún no tiene un WhatsApp configurado')
      const id = nextId(db.domicilios)
      const texto = [
        `Hola, soy ${user.nombres} ${user.apellidos} (${user.telefono ?? 'sin teléfono'}).`,
        `Solicito ${data.tipo === 'RECOGIDA' ? 'una recogida' : 'una entrega'} del equipo: ${equipo}${codigo ? ` (orden ${codigo})` : ''}.`,
        data.tipo === 'RECOGIDA'
          ? `Recoger en: ${data.direccion.trim()}${data.barrio ? `, ${data.barrio}` : ''}.`
          : `Entregar en: ${data.direccion.trim()}${data.barrio ? `, ${data.barrio}` : ''}.`,
        db.configuracion.direccionTaller
          ? `${data.tipo === 'RECOGIDA' ? 'Llevar al taller' : 'Recoger en el taller'}: ${db.configuracion.direccionTaller}.`
          : '',
        data.referencias ? `Referencias: ${data.referencias}.` : '',
        data.fechaPreferida
          ? `Fecha: ${data.fechaPreferida}${data.ventanaHoraria ? `, ${data.ventanaHoraria}` : ''}.`
          : '',
        `Solicitud #${id}.`,
      ]
        .filter(Boolean)
        .join(' ')
      const nuevo: SolicitudDomicilio = {
        id,
        ordenId: data.ordenId,
        codigoSeguimiento: codigo,
        tipo: data.tipo,
        estado: 'PENDIENTE',
        direccion: data.direccion.trim(),
        barrio: data.barrio?.trim() || undefined,
        referencias: data.referencias?.trim() || undefined,
        ventanaHoraria: data.ventanaHoraria?.trim() || undefined,
        fechaPreferida: data.fechaPreferida || undefined,
        whatsappUrl: `https://wa.me/${numero}?text=${encodeURIComponent(texto)}`,
        clienteNombre: `${user.nombres} ${user.apellidos}`,
        clienteTelefono: user.telefono ?? '',
        fechaCreacion: new Date().toISOString(),
      }
      db.domicilios.push(nuevo)
      return created(nuevo)
    },
  },
  {
    method: 'PATCH',
    path: '/domicilios/:id/estado',
    roles: ['CLIENTE', 'TECNICO'],
    handler: (ctx) => {
      const d = db.domicilios.find((x) => x.id === Number(ctx.pathParams.id))
      if (!d) throw new HttpError(404, 'Solicitud no encontrada')
      const { estado, motivo } = body<{ estado: EstadoDomicilio; motivo?: string }>(ctx.data)
      const activa = d.estado === 'PENDIENTE' || d.estado === 'CONFIRMADA'
      if (ctx.user!.rol === 'CLIENTE') {
        if (d.clienteNombre !== `${ctx.user!.nombres} ${ctx.user!.apellidos}`)
          throw new HttpError(404, 'Solicitud no encontrada')
        if (estado !== 'CANCELADA') throw new HttpError(403, 'Solo puedes cancelar tu solicitud')
        if (!motivo?.trim()) throw new HttpError(400, 'Indica el motivo de la cancelación')
        if (!activa) throw new HttpError(409, 'Esta solicitud ya no se puede cancelar')
        d.estado = 'CANCELADA'
        d.motivoCancelacion = motivo.trim()
        return ok(d)
      }
      const siguiente: Partial<Record<EstadoDomicilio, EstadoDomicilio>> = {
        PENDIENTE: 'CONFIRMADA',
        CONFIRMADA: d.tipo === 'RECOGIDA' ? 'RECOGIDA' : 'ENTREGADA',
      }
      if (siguiente[d.estado] !== estado)
        throw new HttpError(409, `No se puede pasar de ${d.estado} a ${estado}`)
      d.estado = estado
      return ok(d)
    },
  },
]
