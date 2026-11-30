// Tipos del dominio de RepairSystem.
// Fuente de verdad: contrato-api.md y CONTEXTO_FRONTEND.md (sección 5).
// No renombrar campos: el backend responde EXACTAMENTE así.

// ─── Enumeraciones ────────────────────────────────────────────────
export type Rol = 'CLIENTE' | 'TECNICO' | 'ADMIN'
export type EstadoUsuario = 'ACTIVO' | 'PENDIENTE' | 'RECHAZADO' | 'INACTIVO' | 'BLOQUEADO'
export type EstadoOrden =
  | 'RECIBIDO'
  | 'EN_DIAGNOSTICO'
  | 'ESPERANDO_APROBACION'
  | 'EN_REPARACION'
  | 'REPARADO'
  | 'ENTREGADO'
  | 'CANCELADO'
export type GrupoEstado = 'NO_INICIADA' | 'EN_PROCESO' | 'TERMINADA' | 'CANCELADA'
export type Prioridad = 'BAJA' | 'NORMAL' | 'ALTA' | 'URGENTE'
export type TipoDispositivo =
  'CELULAR' | 'PORTATIL' | 'TABLET' | 'CONSOLA' | 'TELEVISOR' | 'CONTROL' | 'OTRO'
export type EstadoCotizacion =
  'PENDIENTE_REVISION' | 'COTIZADA' | 'APROBADA' | 'RECHAZADA' | 'VENCIDA'
export type EstadoDomicilio = 'PENDIENTE' | 'CONFIRMADA' | 'RECOGIDA' | 'ENTREGADA' | 'CANCELADA'
export type Verificacion = 'PENDIENTE' | 'APROBADO' | 'RECHAZADO'
export type MetodoPago = 'EFECTIVO' | 'TRANSFERENCIA'
export type CategoriaTienda =
  'CONTROLES' | 'CABLES' | 'CABEZALES' | 'KITS_LIMPIEZA' | 'PANTALLAS' | 'BATERIAS' | 'OTROS'
export type DiaLaboral = 'LUN' | 'MAR' | 'MIE' | 'JUE' | 'VIE' | 'SAB' | 'DOM'
export type TipoNotificacion =
  | 'ORDEN_CREADA'
  | 'ORDEN_ESTADO'
  | 'ORDEN_RESPUESTA'
  | 'COTIZACION_REVISION'
  | 'COTIZACION_APROBADA'
  | 'DOMICILIO_NUEVO'
  | 'DOMICILIO_ESTADO'
  | 'RESENA_NUEVA'
  | 'STOCK_BAJO'
  | 'NOTICIA'
  | 'MENSAJE_NUEVO'
export type CanalNotificacion = 'APP' | 'CORREO' | 'TELEGRAM'
export type PeriodoEstadistica = 'SEMANA' | 'MES'
export type TipoNoticia = 'PROMOCION' | 'NOVEDAD' | 'AVISO' | 'CONSEJO'

// ─── Genéricos ────────────────────────────────────────────────────
export interface Page<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface ApiError {
  status: number
  error: string
  message: string
  details: string[]
  timestamp: string
  path: string
}

// ─── Autenticación y usuarios ─────────────────────────────────────
export interface Usuario {
  id: number
  nombres: string
  apellidos: string
  email: string
  rol: Rol
  estado: EstadoUsuario
}

export interface LoginResponse {
  token: string
  expiresIn: number
  usuario: Usuario
}

export interface TecnicoPendiente {
  id: number
  nombres: string
  apellidos: string
  email: string
  nombreTaller: string
  verificacion: Verificacion
  motivoRechazo?: string
  certificadoUrl: string
  fechaCarga: string
}

// ─── Dispositivos ─────────────────────────────────────────────────
export interface Dispositivo {
  id: number
  clienteId: number
  tipo: TipoDispositivo
  marca: string
  modelo: string
  serial?: string
  descripcion?: string
  activo: boolean
}

export interface ClienteResumen {
  id: number
  nombres: string
  apellidos: string
  documento: string
  telefono: string
  email: string
}

// ─── Órdenes ──────────────────────────────────────────────────────
export interface PasoLineaTiempo {
  estado: EstadoOrden
  fecha: string
  nota?: string
}

export interface Orden {
  id: number
  codigoSeguimiento: string
  dispositivo: Dispositivo
  clienteNombre: string
  estado: EstadoOrden
  grupo: GrupoEstado
  prioridad: Prioridad
  fallaReportada: string
  diagnostico?: string
  horasEstimadas: number
  fechaIngreso: string
  fechaEntregaEstimada?: string
  fechaEntrega?: string
  costoManoObra: number
  costoMateriales: number
  total: number
  saldoPendiente: number
  garantiaDias: number
  progreso: number
}

export interface OrdenDetalle extends Orden {
  lineaTiempo: PasoLineaTiempo[]
  materiales: MaterialUsado[]
  pagos: Pago[]
  fotos: FotoOrden[]
  resena?: Resena
}

// url es relativa a la API (p. ej. /api/archivos/fotos/ab12.jpg).
// Se usa con urlArchivo(foto.url) => `${VITE_API_URL ?? ''}${foto.url}`.
export interface FotoOrden {
  id: number
  url: string
  momento: 'RECEPCION' | 'PROCESO' | 'ENTREGA'
  descripcion?: string
}

export interface Pago {
  id: number
  monto: number
  metodo: MetodoPago
  fecha: string
  notas?: string
}

export interface CrearOrdenRequest {
  clienteId: number
  dispositivoId: number
  fallaReportada: string
  prioridad?: Prioridad
  horasEstimadas?: number
  garantiaDias?: number
}

export interface CambiarEstadoRequest {
  estado: EstadoOrden
  diagnostico?: string
  nota?: string
}

export interface RespuestaOrdenRequest {
  accion: 'APROBAR' | 'RECHAZAR'
  motivo?: string
}

// Al menos uno de los dos campos.
export interface AjustarCostosRequest {
  horasEstimadas?: number
  costoManoObra?: number
}

export interface Seguimiento {
  codigoSeguimiento: string
  tipo: TipoDispositivo
  marca: string
  modelo: string
  estado: EstadoOrden
  grupo: GrupoEstado
  progreso: number
  fechaIngreso: string
  fechaEntregaEstimada?: string
  lineaTiempo: PasoLineaTiempo[]
}

// ─── Cotizaciones ─────────────────────────────────────────────────
export interface Cotizacion {
  id: number
  estado: EstadoCotizacion
  tipoDispositivo: TipoDispositivo
  marca: string
  modelo: string
  problema: string
  descripcion?: string
  costoMateriales: number
  costoManoObra: number
  margenPorcentaje: number
  total: number
  horasEstimadas: number
  fechaEntregaEstimada?: string
  vigenteHasta?: string
  fechaCreacion: string
  clienteNombre: string
  dispositivoId?: number
  ordenId?: number
  codigoSeguimiento?: string
}

export interface CrearCotizacionRequest {
  dispositivoId?: number
  tipoDispositivo?: TipoDispositivo
  marca?: string
  modelo?: string
  problema: string
  descripcion?: string
}

export interface AjustarCotizacionRequest {
  horasEstimadas?: number
  costoMateriales?: number
  costoManoObra?: number
  margenPorcentaje?: number
}

export interface RespuestaCotizacionRequest {
  accion: 'APROBAR' | 'RECHAZAR'
}

// ─── Materiales, compras y proveedores ────────────────────────────
export interface Material {
  id: number
  nombre: string
  categoria: string
  unidad: string
  costoUnitario: number
  stock: number
  stockMinimo: number
  activo: boolean
}

export interface MaterialUsado {
  materialId: number
  nombre: string
  cantidad: number
  costoUnitario: number
}

export interface CompraMaterial {
  id: number
  materialId: number
  cantidad: number
  costoTotal: number
  fecha: string
}

export interface MaterialRequest {
  nombre: string
  categoria: string
  unidad?: string
  costoUnitario: number
  stock?: number
  stockMinimo: number
  proveedorId?: number
  activo?: boolean
}

export interface CompraRequest {
  cantidad: number
  costoTotal: number
  proveedorId?: number
  notas?: string
}

export interface UsarMaterialRequest {
  materialId: number
  cantidad: number
}

export interface Proveedor {
  id: number
  nombre: string
  nit?: string
  telefono?: string
  correo?: string
  direccion?: string
}

// ─── Pagos ────────────────────────────────────────────────────────
export interface PagoRequest {
  monto: number
  metodo: MetodoPago
  notas?: string
}

// Forma exacta de la respuesta del contrato.
export interface PagosOrden {
  pagos: Pago[]
  total: number
  pagado: number
  saldoPendiente: number
}

// ─── Domicilios ───────────────────────────────────────────────────
export interface SolicitudDomicilio {
  id: number
  ordenId?: number
  codigoSeguimiento?: string
  tipo: 'RECOGIDA' | 'ENTREGA'
  estado: EstadoDomicilio
  direccion: string
  barrio?: string
  referencias?: string
  ventanaHoraria?: string
  fechaPreferida?: string
  whatsappUrl: string
  motivoCancelacion?: string
  clienteNombre: string
  clienteTelefono: string
  fechaCreacion: string
}

export interface CrearDomicilioRequest {
  tipo: 'RECOGIDA' | 'ENTREGA'
  ordenId?: number
  direccion: string
  barrio?: string
  referencias?: string
  ventanaHoraria?: string
  fechaPreferida?: string
}

export interface CambiarEstadoDomicilioRequest {
  estado: EstadoDomicilio
  motivo?: string
}

// ─── Calendario ───────────────────────────────────────────────────
export interface EventoCalendario {
  ordenId: number
  codigoSeguimiento: string
  titulo: string
  clienteNombre: string
  inicio: string
  fin: string
  prioridad: Prioridad
  estado: EstadoOrden
}

export interface Disponibilidad {
  horas: number
  fechaEntregaEstimada: string
}

// ─── Chat ─────────────────────────────────────────────────────────
export interface Conversacion {
  id: number
  clienteId: number
  clienteNombre: string
  ultimoMensaje?: string
  noLeidos: number
  fecha?: string
}

export interface Mensaje {
  id: number
  conversacionId: number
  remitenteRol: 'CLIENTE' | 'TECNICO'
  texto: string
  fecha: string
  leido: boolean
}

// ─── Noticias y tienda ────────────────────────────────────────────
export interface Noticia {
  id: number
  titulo: string
  texto: string
  tipo: TipoNoticia
  enlace?: string
  imagenUrl?: string
  publicadaDesde: string
  vigenteHasta?: string
  vigente: boolean
  nueva: boolean
}

export interface NoticiaRequest {
  titulo: string
  texto: string
  tipo?: TipoNoticia
  enlace?: string
  imagenUrl?: string
  vigenteHasta?: string
}

export interface EnlaceTienda {
  id: number
  marca: string
  modelo?: string
  categoria: CategoriaTienda
  nombre: string
  url: string
  tienda: string
}

export interface EnlaceTiendaRequest {
  marca: string
  modelo?: string
  categoria: CategoriaTienda
  nombre: string
  url: string
  tienda: string
}

export interface MarcaTienda {
  marca: string
  cantidad: number
}

// ─── Reseñas ──────────────────────────────────────────────────────
export interface Resena {
  id: number
  ordenId: number
  calificacion: number
  comentario?: string
  fecha: string
}

export interface CrearResenaRequest {
  calificacion: number
  comentario?: string
}

export interface ResenaTecnico extends Resena {
  codigoSeguimiento: string
  dispositivo: string
  clienteNombre: string
}

export interface ResenasResponse {
  promedio: number | null
  total: number
  resenas: ResenaTecnico[]
}

// ─── Notificaciones ───────────────────────────────────────────────
export interface Notificacion {
  id: number
  tipo: TipoNotificacion
  titulo: string
  mensaje: string
  enlaceInterno?: string
  leida: boolean
  fecha: string
}

export interface PreferenciaNotificacion {
  canal: CanalNotificacion
  activo: boolean
  telegramChatId?: string
}

// ─── Configuración del taller y catálogo ──────────────────────────
// El CLIENTE recibe tarifaHora y margenPorcentaje en null.
export interface ConfiguracionTaller {
  tarifaHora: number | null
  margenPorcentaje: number | null
  horasPorDia: number
  horaInicio: string
  horaFin: string
  diasLaborales: DiaLaboral[]
  telefonoWhatsapp?: string
  mensajeriaNombre?: string
  mensajeriaWhatsapp?: string
  direccionTaller?: string
  garantiaDiasPorDefecto: number
}

export interface ServicioCatalogo {
  id: number
  tipoDispositivo: TipoDispositivo
  marca: string
  modelo?: string
  problema: string
  horasEstimadas: number
  materiales: { materialId: number; nombre: string; cantidad: number; costoUnitario: number }[]
  costoMateriales: number
  activo: boolean
}

export interface ServicioRequest {
  tipoDispositivo: TipoDispositivo
  marca: string
  modelo?: string
  problema: string
  horasEstimadas: number
  materiales?: { materialId: number; cantidad: number }[]
  activo?: boolean
}

export interface OpcionesCatalogo {
  tipos: TipoDispositivo[]
  marcas: string[]
  modelosPorMarca: Record<string, string[]>
  problemas: string[]
  servicios: {
    id: number
    tipoDispositivo: TipoDispositivo
    marca: string
    modelo?: string
    problema: string
  }[]
}

// ─── Estadísticas (solo técnico) ──────────────────────────────────
export interface ResumenEstadisticas {
  ordenesEnProceso: number
  ordenesNoIniciadas: number
  entregasHoy: number
  alertasStock: number
  satisfaccionPromedio: number | null
  totalResenas: number
  domiciliosPendientes: number
  cotizacionesPorRevisar: number
  mensajesSinLeer: number
}

export interface DiaCarga {
  fecha: string
  ingresadas: number
  entregadas: number
  horasProgramadas: number
}

export interface CargaTrabajo {
  periodo: PeriodoEstadistica
  desde: string
  hasta: string
  dias: DiaCarga[]
  totalIngresadas: number
  totalEntregadas: number
  totalHorasProgramadas: number
}

export interface ProyectosEstadistica {
  noIniciadas: number
  enProceso: number
  terminadas: number
  canceladas: number
  total: number
  porEstado: Record<EstadoOrden, number>
}

export interface Satisfaccion {
  promedio: number | null
  total: number
  distribucion: { calificacion: number; cantidad: number }[]
}

export interface DiaFinanzas {
  fecha: string
  ingresos: number
  gastos: number
}

export interface Finanzas {
  periodo: PeriodoEstadistica
  desde: string
  hasta: string
  dias: DiaFinanzas[]
  totalIngresos: number
  totalGastos: number
  balance: number
}

// ─── Existente (no del contrato) ──────────────────────────────────
export interface HealthStatus {
  status: string
  service: string
  timestamp: string
}
