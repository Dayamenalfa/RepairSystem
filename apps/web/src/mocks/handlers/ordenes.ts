import { db, nextId } from '../db'
import { recalcularAgenda } from '../agenda'
import { HttpError, created, ok, type RouteDef } from '.'
import { GRUPO_DE, PROGRESO_DE, TRANSICIONES, ordenCerrada } from '@/lib/ordenEstados'
import type { SeedUsuario } from '../seed'
import type {
  Dispositivo,
  EstadoOrden,
  FotoOrden,
  MaterialUsado,
  OrdenDetalle,
  Page,
  Pago,
  PagosOrden,
  Prioridad,
  Resena,
} from '@/types'

function body<T>(data: unknown): T {
  return (typeof data === 'string' ? JSON.parse(data) : data) as T
}

function buscar(id: number): OrdenDetalle {
  const orden = db.ordenes.find((o) => o.id === id)
  if (!orden) throw new HttpError(404, 'Orden no encontrada')
  return orden
}

function sumaPagos(o: OrdenDetalle): number {
  return o.pagos.reduce((s, p) => s + p.monto, 0)
}

// total = mano de obra + materiales; saldo = total − abonos (contrato-api.md).
function recalcularTotales(o: OrdenDetalle) {
  o.costoMateriales = o.materiales.reduce((s, m) => s + m.cantidad * m.costoUnitario, 0)
  o.total = o.costoManoObra + o.costoMateriales
  o.saldoPendiente = o.total - sumaPagos(o)
}

function resumenPagos(o: OrdenDetalle): PagosOrden {
  return { pagos: o.pagos, total: o.total, pagado: sumaPagos(o), saldoPendiente: o.saldoPendiente }
}

function notificarCliente(o: OrdenDetalle, titulo: string, mensaje: string) {
  db.notificaciones.push({
    id: nextId(db.notificaciones),
    usuarioId: o.dispositivo.clienteId,
    tipo: 'ORDEN_ESTADO',
    titulo,
    mensaje,
    enlaceInterno: `/cliente/reparaciones/${o.id}`,
    leida: false,
    fecha: new Date().toISOString(),
  })
}

interface NuevaOrden {
  cliente: SeedUsuario
  dispositivo: Dispositivo
  falla: string
  prioridad?: Prioridad
  horas?: number
  garantiaDias?: number
  // Si se indica, reemplaza horas × tarifa (p. ej. el precio aprobado de una cotización).
  costoManoObra?: number
}

// Crea la orden en estado RECIBIDO, recalcula la agenda y avisa al cliente.
// La usan POST /ordenes (técnico) y la aprobación de una cotización (cliente).
export function crearOrdenMock(n: NuevaOrden): OrdenDetalle {
  const ahora = new Date().toISOString()
  const consecutivo = nextId(db.ordenes)
  const horas = n.horas ?? 0
  const orden: OrdenDetalle = {
    id: consecutivo,
    codigoSeguimiento: `RS-2026-${String(consecutivo).padStart(4, '0')}`,
    dispositivo: n.dispositivo,
    clienteNombre: `${n.cliente.nombres} ${n.cliente.apellidos}`,
    estado: 'RECIBIDO',
    grupo: GRUPO_DE.RECIBIDO,
    prioridad: n.prioridad ?? 'NORMAL',
    fallaReportada: n.falla.trim(),
    horasEstimadas: horas,
    fechaIngreso: ahora,
    costoManoObra: n.costoManoObra ?? Math.round(horas * (db.configuracion.tarifaHora ?? 0)),
    costoMateriales: 0,
    total: 0,
    saldoPendiente: 0,
    garantiaDias: n.garantiaDias ?? db.configuracion.garantiaDiasPorDefecto,
    progreso: PROGRESO_DE.RECIBIDO,
    lineaTiempo: [{ estado: 'RECIBIDO', fecha: ahora, nota: 'Equipo recibido en taller' }],
    materiales: [],
    pagos: [],
    fotos: [],
  }
  recalcularTotales(orden)
  db.ordenes.push(orden)
  recalcularAgenda()
  notificarCliente(
    orden,
    'Recibimos tu equipo',
    `${n.dispositivo.marca} ${n.dispositivo.modelo} quedó registrado con el código ${orden.codigoSeguimiento}.`,
  )
  return orden
}

function leerArchivo(file: File): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => resolve(String(reader.result))
    reader.onerror = () => reject(reader.error)
    reader.readAsDataURL(file)
  })
}

export const ordenesRoutes: RouteDef[] = [
  {
    method: 'GET',
    path: '/ordenes',
    roles: ['CLIENTE', 'TECNICO'],
    handler: (ctx) => {
      recalcularAgenda()
      let lista = [...db.ordenes]
      if (ctx.user?.rol === 'CLIENTE') {
        lista = lista.filter((o) => o.dispositivo.clienteId === ctx.user!.id)
      }
      if (ctx.query.grupo) lista = lista.filter((o) => o.grupo === ctx.query.grupo)
      if (ctx.query.estado) lista = lista.filter((o) => o.estado === ctx.query.estado)
      if (ctx.query.prioridad) lista = lista.filter((o) => o.prioridad === ctx.query.prioridad)
      if (ctx.query.clienteId)
        lista = lista.filter((o) => o.dispositivo.clienteId === Number(ctx.query.clienteId))
      if (ctx.query.dispositivoId)
        lista = lista.filter((o) => o.dispositivo.id === Number(ctx.query.dispositivoId))
      // Más recientes primero
      lista.sort((a, b) => new Date(b.fechaIngreso).getTime() - new Date(a.fechaIngreso).getTime())

      const page = Number(ctx.query.page ?? 0)
      const size = Number(ctx.query.size ?? 20)
      const totalElements = lista.length
      const content = lista.slice(page * size, (page + 1) * size)

      const res: Page<unknown> = {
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
    method: 'GET',
    path: '/ordenes/:id',
    roles: ['CLIENTE', 'TECNICO'],
    handler: (ctx) => {
      recalcularAgenda()
      const orden = buscar(Number(ctx.pathParams.id))
      if (ctx.user?.rol === 'CLIENTE' && orden.dispositivo.clienteId !== ctx.user.id) {
        throw new HttpError(404, 'Orden no encontrada')
      }
      // El contrato exige que resena venga null si no existe
      return ok({ ...orden, resena: orden.resena ?? null })
    },
  },
  {
    method: 'POST',
    path: '/ordenes',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const data = body<{
        clienteId: number
        dispositivoId: number
        fallaReportada: string
        prioridad?: Prioridad
        horasEstimadas?: number
        garantiaDias?: number
      }>(ctx.data)
      const cliente = db.usuarios.find((u) => u.id === data.clienteId && u.rol === 'CLIENTE')
      if (!cliente) throw new HttpError(404, 'Cliente no encontrado')
      const dispositivo = db.dispositivos.find(
        (d) => d.id === data.dispositivoId && d.clienteId === cliente.id && d.activo,
      )
      if (!dispositivo) throw new HttpError(404, 'Dispositivo no encontrado')
      if (!data.fallaReportada?.trim()) throw new HttpError(400, 'Describe la falla reportada')

      const orden = crearOrdenMock({
        cliente,
        dispositivo,
        falla: data.fallaReportada,
        prioridad: data.prioridad,
        horas: data.horasEstimadas,
        garantiaDias: data.garantiaDias,
      })
      return created({ ...orden, resena: null })
    },
  },
  {
    method: 'PATCH',
    path: '/ordenes/:id/estado',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const orden = buscar(Number(ctx.pathParams.id))
      const data = body<{ estado: EstadoOrden; diagnostico?: string; nota?: string }>(ctx.data)
      if (!TRANSICIONES[orden.estado].includes(data.estado)) {
        throw new HttpError(409, `No se puede pasar de ${orden.estado} a ${data.estado}`)
      }
      orden.estado = data.estado
      orden.grupo = GRUPO_DE[data.estado]
      orden.progreso = data.estado === 'CANCELADO' ? orden.progreso : PROGRESO_DE[data.estado]
      if (data.diagnostico?.trim()) orden.diagnostico = data.diagnostico.trim()
      const ahora = new Date().toISOString()
      if (data.estado === 'ENTREGADO') orden.fechaEntrega = ahora
      orden.lineaTiempo.push({
        estado: data.estado,
        fecha: ahora,
        nota: data.nota?.trim() || undefined,
      })
      recalcularAgenda()
      notificarCliente(
        orden,
        'Tu reparación cambió de estado',
        `${orden.dispositivo.marca} ${orden.dispositivo.modelo}: ahora está en estado ${data.estado}.`,
      )
      return ok({ ...orden, resena: orden.resena ?? null })
    },
  },
  {
    method: 'PATCH',
    path: '/ordenes/:id/respuesta',
    roles: ['CLIENTE'],
    handler: (ctx) => {
      const orden = buscar(Number(ctx.pathParams.id))
      if (orden.dispositivo.clienteId !== ctx.user!.id)
        throw new HttpError(404, 'Orden no encontrada')
      if (orden.estado !== 'ESPERANDO_APROBACION')
        throw new HttpError(409, 'La orden no está esperando tu aprobación')
      const data = body<{ accion: 'APROBAR' | 'RECHAZAR'; motivo?: string }>(ctx.data)
      const destino: EstadoOrden = data.accion === 'APROBAR' ? 'EN_REPARACION' : 'CANCELADO'
      orden.estado = destino
      orden.grupo = GRUPO_DE[destino]
      if (destino === 'EN_REPARACION') orden.progreso = PROGRESO_DE[destino]
      const nota =
        data.accion === 'APROBAR'
          ? 'El cliente aprobó el costo'
          : `El cliente rechazó el costo${data.motivo?.trim() ? `: ${data.motivo.trim()}` : ''}`
      orden.lineaTiempo.push({ estado: destino, fecha: new Date().toISOString(), nota })
      recalcularAgenda()
      return ok({ ...orden, resena: orden.resena ?? null })
    },
  },
  {
    method: 'PATCH',
    path: '/ordenes/:id/prioridad',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const orden = buscar(Number(ctx.pathParams.id))
      orden.prioridad = body<{ prioridad: Prioridad }>(ctx.data).prioridad
      recalcularAgenda()
      return ok({ ...orden, resena: orden.resena ?? null })
    },
  },
  {
    method: 'PATCH',
    path: '/ordenes/:id/costos',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const orden = buscar(Number(ctx.pathParams.id))
      const data = body<{ horasEstimadas?: number; costoManoObra?: number }>(ctx.data)
      if (data.horasEstimadas === undefined && data.costoManoObra === undefined)
        throw new HttpError(400, 'Indica las horas o la mano de obra')
      if ((data.horasEstimadas ?? 0) < 0 || (data.costoManoObra ?? 0) < 0)
        throw new HttpError(400, 'Los valores no pueden ser negativos')
      if (ordenCerrada(orden.estado))
        throw new HttpError(409, 'La orden ya está cerrada y no admite cambios')
      if (data.horasEstimadas !== undefined) orden.horasEstimadas = data.horasEstimadas
      if (data.costoManoObra !== undefined) orden.costoManoObra = data.costoManoObra
      recalcularTotales(orden)
      recalcularAgenda()
      return ok({ ...orden, resena: orden.resena ?? null })
    },
  },
  {
    method: 'POST',
    path: '/ordenes/:id/materiales',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const orden = buscar(Number(ctx.pathParams.id))
      const data = body<{ materialId: number; cantidad: number }>(ctx.data)
      const material = db.materiales.find((m) => m.id === data.materialId)
      if (!material) throw new HttpError(404, 'Material no encontrado')
      if (ordenCerrada(orden.estado))
        throw new HttpError(409, 'La orden ya está cerrada y no admite materiales')
      if (!(data.cantidad > 0)) throw new HttpError(400, 'La cantidad debe ser mayor que cero')
      if (data.cantidad > material.stock)
        throw new HttpError(409, `Solo quedan ${material.stock} ${material.unidad}(s) en stock`)

      material.stock -= data.cantidad
      const existente = orden.materiales.find((m) => m.materialId === material.id)
      let usado: MaterialUsado
      if (existente) {
        existente.cantidad += data.cantidad
        usado = existente
      } else {
        usado = {
          materialId: material.id,
          nombre: material.nombre,
          cantidad: data.cantidad,
          costoUnitario: material.costoUnitario,
        }
        orden.materiales.push(usado)
      }
      recalcularTotales(orden)
      return created(usado)
    },
  },
  {
    method: 'POST',
    path: '/ordenes/:id/pagos',
    roles: ['TECNICO'],
    handler: (ctx) => {
      const orden = buscar(Number(ctx.pathParams.id))
      const data = body<{ monto: number; metodo: Pago['metodo']; notas?: string }>(ctx.data)
      if (orden.estado === 'CANCELADO') throw new HttpError(409, 'La orden está cancelada')
      if (!(data.monto > 0)) throw new HttpError(400, 'El monto debe ser mayor que cero')
      if (data.monto > orden.saldoPendiente)
        throw new HttpError(409, 'El abono supera el saldo pendiente')
      const pago: Pago = {
        id: nextId(db.ordenes.flatMap((o) => o.pagos)),
        monto: data.monto,
        metodo: data.metodo,
        fecha: new Date().toISOString(),
        notas: data.notas?.trim() || undefined,
      }
      orden.pagos.push(pago)
      recalcularTotales(orden)
      return created(resumenPagos(orden))
    },
  },
  {
    method: 'GET',
    path: '/ordenes/:id/pagos',
    roles: ['CLIENTE', 'TECNICO'],
    handler: (ctx) => {
      const orden = buscar(Number(ctx.pathParams.id))
      if (ctx.user?.rol === 'CLIENTE' && orden.dispositivo.clienteId !== ctx.user.id)
        throw new HttpError(404, 'Orden no encontrada')
      return ok(resumenPagos(orden))
    },
  },
  {
    method: 'POST',
    path: '/ordenes/:id/fotos',
    roles: ['TECNICO'],
    handler: async (ctx) => {
      const orden = buscar(Number(ctx.pathParams.id))
      const form = ctx.data as FormData
      const archivo = form.get('archivo')
      if (!(archivo instanceof File)) throw new HttpError(400, 'Falta el archivo')
      if (!['image/jpeg', 'image/png'].includes(archivo.type))
        throw new HttpError(400, 'Solo se aceptan imágenes JPG o PNG')
      if (orden.fotos.length >= 12) throw new HttpError(409, 'La orden ya tiene 12 fotos')
      const descripcion = form.get('descripcion')
      const foto: FotoOrden = {
        id: nextId(db.ordenes.flatMap((o) => o.fotos)),
        // En la API real es una ruta relativa; en el mock guardamos la imagen en la propia URL.
        url: await leerArchivo(archivo),
        momento: String(form.get('momento')) as FotoOrden['momento'],
        descripcion: typeof descripcion === 'string' && descripcion ? descripcion : undefined,
      }
      orden.fotos.push(foto)
      return created(foto)
    },
  },
  {
    method: 'POST',
    path: '/ordenes/:id/resena',
    roles: ['CLIENTE'],
    handler: (ctx) => {
      const id = Number(ctx.pathParams.id)
      const orden = db.ordenes.find((o) => o.id === id)
      if (!orden) throw new HttpError(404, 'Orden no encontrada')
      if (orden.dispositivo.clienteId !== ctx.user!.id)
        throw new HttpError(404, 'Orden no encontrada')
      if (orden.estado !== 'ENTREGADO') throw new HttpError(409, 'La orden no está entregada')
      if (orden.resena) throw new HttpError(409, 'La orden ya tiene una reseña')

      const data = body<{ calificacion: number; comentario?: string }>(ctx.data)
      const nueva: Resena = {
        id: nextId(db.ordenes.map((o) => o.resena).filter(Boolean) as Resena[]),
        ordenId: id,
        calificacion: data.calificacion,
        comentario: data.comentario || undefined,
        fecha: new Date().toISOString(),
      }
      orden.resena = nueva
      return created(nueva)
    },
  },
]
