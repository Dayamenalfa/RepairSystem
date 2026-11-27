import { db, nextId } from '../db'
import { calcularAgenda } from '../agenda'
import { crearOrdenMock } from './ordenes'
import { HttpError, created, ok, type RouteDef } from '.'
import type { SeedUsuario } from '../seed'
import type {
  Cotizacion,
  AjustarCotizacionRequest,
  CrearCotizacionRequest,
  Dispositivo,
  OpcionesCatalogo,
  Page,
  ServicioCatalogo,
} from '@/types'

const sinTildes = (s: string) => s.toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g, '').trim()

function body<T>(data: unknown): T {
  return (typeof data === 'string' ? JSON.parse(data) : data) as T
}

// Una cotización emitida vale 7 días; pasado ese plazo queda VENCIDA (al consultar).
function marcarVencidas() {
  const ahora = Date.now()
  for (const c of db.cotizaciones) {
    if (c.estado === 'COTIZADA' && c.vigenteHasta && new Date(c.vigenteHasta).getTime() < ahora)
      c.estado = 'VENCIDA'
  }
}

function buscarServicio(
  tipo: string,
  marca: string,
  modelo: string,
  problema: string,
): ServicioCatalogo | undefined {
  const candidatos = db.servicios.filter(
    (s) =>
      s.activo &&
      s.tipoDispositivo === tipo &&
      sinTildes(s.marca) === sinTildes(marca) &&
      sinTildes(s.problema) === sinTildes(problema),
  )
  return (
    candidatos.find((s) => s.modelo && sinTildes(s.modelo) === sinTildes(modelo)) ??
    candidatos.find((s) => !s.modelo)
  )
}

// total = (materiales + horas × tarifa) × (1 + margen/100), a 2 decimales.
function fechaEstimadaPara(horas: number): string {
  const eventos = calcularAgenda()
  const base = eventos.length ? new Date(eventos[eventos.length - 1].fin) : new Date()
  base.setDate(base.getDate() + Math.max(1, Math.ceil(horas / db.configuracion.horasPorDia)))
  return base.toISOString()
}

// Las cotizaciones de ejemplo no traen clienteId: se reconocen por el nombre del cliente.
function propia(c: Cotizacion & { clienteId?: number }, u: SeedUsuario) {
  return c.clienteId === u.id || c.clienteNombre === `${u.nombres} ${u.apellidos}`
}

export const cotizacionesRoutes: RouteDef[] = [
  {
    method: 'GET',
    path: '/catalogo/opciones',
    roles: ['CLIENTE', 'TECNICO'],
    handler: () => {
      const activos = db.servicios.filter((s) => s.activo)
      const modelosPorMarca: Record<string, string[]> = {}
      for (const s of activos) {
        modelosPorMarca[s.marca] ??= []
        if (s.modelo && !modelosPorMarca[s.marca].includes(s.modelo))
          modelosPorMarca[s.marca].push(s.modelo)
      }
      const opciones: OpcionesCatalogo = {
        tipos: [...new Set(activos.map((s) => s.tipoDispositivo))],
        marcas: [...new Set(activos.map((s) => s.marca))].sort(),
        modelosPorMarca,
        problemas: [...new Set(activos.map((s) => s.problema))].sort(),
        servicios: activos.map((s) => ({
          id: s.id,
          tipoDispositivo: s.tipoDispositivo,
          marca: s.marca,
          modelo: s.modelo,
          problema: s.problema,
        })),
      }
      return ok(opciones)
    },
  },
  {
    method: 'POST',
    path: '/cotizaciones',
    roles: ['CLIENTE'],
    handler: (ctx) => {
      const data = body<CrearCotizacionRequest>(ctx.data)
      const user = ctx.user!
      if (!data.problema?.trim()) throw new HttpError(400, 'Indica el problema del equipo')

      let tipo = data.tipoDispositivo
      let marca = data.marca?.trim()
      let modelo = data.modelo?.trim()
      let dispositivo: Dispositivo | undefined
      if (data.dispositivoId) {
        dispositivo = db.dispositivos.find(
          (d) => d.id === data.dispositivoId && d.clienteId === user.id && d.activo,
        )
        if (!dispositivo) throw new HttpError(404, 'Dispositivo no encontrado')
        tipo = dispositivo.tipo
        marca = dispositivo.marca
        modelo = dispositivo.modelo
      }
      if (!tipo || !marca || !modelo)
        throw new HttpError(400, 'Indica el tipo, la marca y el modelo del equipo')

      const servicio = buscarServicio(tipo, marca, modelo, data.problema)
      const tarifa = db.configuracion.tarifaHora ?? 0
      const margen = db.configuracion.margenPorcentaje ?? 0
      const ahora = new Date()
      const base: Cotizacion & { clienteId: number } = {
        id: nextId(db.cotizaciones),
        clienteId: user.id,
        estado: 'PENDIENTE_REVISION',
        tipoDispositivo: tipo,
        marca,
        modelo,
        problema: data.problema.trim(),
        descripcion: data.descripcion?.trim() || undefined,
        costoMateriales: 0,
        costoManoObra: 0,
        margenPorcentaje: 0,
        total: 0,
        horasEstimadas: 0,
        fechaCreacion: ahora.toISOString(),
        clienteNombre: `${user.nombres} ${user.apellidos}`,
        dispositivoId: dispositivo?.id,
      }
      if (servicio && tarifa > 0) {
        const manoObra = servicio.horasEstimadas * tarifa
        base.estado = 'COTIZADA'
        base.costoMateriales = servicio.costoMateriales
        base.costoManoObra = manoObra
        base.margenPorcentaje = margen
        base.horasEstimadas = servicio.horasEstimadas
        base.total =
          Math.round((servicio.costoMateriales + manoObra) * (1 + margen / 100) * 100) / 100
        base.fechaEntregaEstimada = fechaEstimadaPara(servicio.horasEstimadas)
        base.vigenteHasta = new Date(ahora.getTime() + 7 * 86_400_000).toISOString()
      } else {
        db.notificaciones.push({
          id: nextId(db.notificaciones),
          usuarioId: db.usuarios.find((u) => u.rol === 'TECNICO' && u.estado === 'ACTIVO')?.id ?? 2,
          tipo: 'COTIZACION_REVISION',
          titulo: 'Cotización por revisar',
          mensaje: `${base.clienteNombre} pidió cotizar ${marca} ${modelo}: ${base.problema}.`,
          enlaceInterno: '/taller/cotizaciones',
          leida: false,
          fecha: ahora.toISOString(),
        })
      }
      db.cotizaciones.push(base)
      return created(base)
    },
  },
  {
    method: 'GET',
    path: '/cotizaciones',
    roles: ['CLIENTE', 'TECNICO'],
    handler: (ctx) => {
      marcarVencidas()
      let lista = [...db.cotizaciones] as (Cotizacion & { clienteId?: number })[]
      if (ctx.user?.rol === 'CLIENTE') lista = lista.filter((c) => propia(c, ctx.user!))
      if (ctx.query.estado) lista = lista.filter((c) => c.estado === ctx.query.estado)
      lista.sort(
        (a, b) => new Date(b.fechaCreacion).getTime() - new Date(a.fechaCreacion).getTime(),
      )
      const page = Number(ctx.query.page ?? 0)
      const size = Number(ctx.query.size ?? 20)
      const res: Page<Cotizacion> = {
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
    method: 'GET',
    path: '/cotizaciones/:id',
    roles: ['CLIENTE', 'TECNICO'],
    handler: (ctx) => {
      marcarVencidas()
      const c = db.cotizaciones.find((x) => x.id === Number(ctx.pathParams.id)) as
        (Cotizacion & { clienteId?: number }) | undefined
      if (!c || (ctx.user!.rol === 'CLIENTE' && !propia(c, ctx.user!)))
        throw new HttpError(404, 'Cotización no encontrada')
      return ok(c)
    },
  },
  {
    // El técnico ajusta o cotiza a mano; lo que no envía conserva su valor.
    method: 'PATCH',
    path: '/cotizaciones/:id',
    roles: ['TECNICO'],
    handler: (ctx) => {
      marcarVencidas()
      const c = db.cotizaciones.find((x) => x.id === Number(ctx.pathParams.id))
      if (!c) throw new HttpError(404, 'Cotización no encontrada')
      if (c.estado === 'APROBADA' || c.estado === 'RECHAZADA')
        throw new HttpError(409, 'Esta cotización ya fue respondida y no se puede cambiar')
      const d = body<AjustarCotizacionRequest>(ctx.data)
      const horas = d.horasEstimadas ?? c.horasEstimadas
      if (!(horas > 0)) throw new HttpError(400, 'Indica las horas estimadas')
      const materiales = d.costoMateriales ?? c.costoMateriales
      const margen = d.margenPorcentaje ?? c.margenPorcentaje
      const manoObra = d.costoManoObra ?? horas * (db.configuracion.tarifaHora ?? 0)
      if (materiales < 0 || manoObra < 0 || margen < 0)
        throw new HttpError(400, 'Los valores no pueden ser negativos')
      const total = Math.round((materiales + manoObra) * (1 + margen / 100) * 100) / 100
      if (!(total > 0)) throw new HttpError(400, 'El total no puede ser 0')
      c.horasEstimadas = horas
      c.costoMateriales = materiales
      c.costoManoObra = manoObra
      c.margenPorcentaje = margen
      c.total = total
      c.estado = 'COTIZADA'
      c.vigenteHasta = new Date(Date.now() + 7 * 86_400_000).toISOString()
      c.fechaEntregaEstimada = fechaEstimadaPara(horas)
      return ok(c)
    },
  },
  {
    method: 'PATCH',
    path: '/cotizaciones/:id/respuesta',
    roles: ['CLIENTE'],
    handler: (ctx) => {
      marcarVencidas()
      const c = db.cotizaciones.find((x) => x.id === Number(ctx.pathParams.id)) as
        (Cotizacion & { clienteId?: number }) | undefined
      if (!c || !propia(c, ctx.user!)) throw new HttpError(404, 'Cotización no encontrada')
      const { accion } = body<{ accion: 'APROBAR' | 'RECHAZAR' }>(ctx.data)
      if (accion === 'RECHAZAR') {
        if (c.estado !== 'COTIZADA' && c.estado !== 'PENDIENTE_REVISION')
          throw new HttpError(409, 'Esta cotización ya no se puede rechazar')
        c.estado = 'RECHAZADA'
        return ok(c)
      }
      if (c.estado !== 'COTIZADA')
        throw new HttpError(
          409,
          c.estado === 'VENCIDA' ? 'La cotización venció' : 'Esta cotización no se puede aprobar',
        )
      const user = ctx.user!
      let dispositivo = c.dispositivoId
        ? db.dispositivos.find((d) => d.id === c.dispositivoId)
        : undefined
      if (!dispositivo) {
        dispositivo = {
          id: nextId(db.dispositivos),
          clienteId: user.id,
          tipo: c.tipoDispositivo,
          marca: c.marca,
          modelo: c.modelo,
          activo: true,
        }
        db.dispositivos.push(dispositivo)
        c.dispositivoId = dispositivo.id
      }
      const orden = crearOrdenMock({
        cliente: user,
        dispositivo,
        falla: c.problema,
        horas: c.horasEstimadas,
        // La orden hereda el precio aprobado: total = mano de obra + materiales cotizados.
        costoManoObra: c.total - c.costoMateriales,
      })
      c.estado = 'APROBADA'
      c.ordenId = orden.id
      c.codigoSeguimiento = orden.codigoSeguimiento
      return ok(c)
    },
  },
]
