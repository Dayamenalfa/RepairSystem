// Tipos compartidos de RepairSystem. Fuente: CONTEXTO_FRONTEND.md § 5 y contrato-api.md.
// REGLA: los nombres de los campos NO se renombran; son el contrato con el backend.

// ---------------------------------------------------------------------------
// Enumeraciones
// ---------------------------------------------------------------------------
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

// ---------------------------------------------------------------------------
// Envoltorios generales
// ---------------------------------------------------------------------------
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

// ---------------------------------------------------------------------------
// Usuarios y autenticación
// ---------------------------------------------------------------------------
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

// ---------------------------------------------------------------------------
// Dispositivos y órdenes
// ---------------------------------------------------------------------------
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

export interface ClienteResumen {
  id: number
  nombres: string
  apellidos: string
  documento: string
  telefono: string
  email: string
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

// ---------------------------------------------------------------------------
// Cotizaciones
// ---------------------------------------------------------------------------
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
}

// ---------------------------------------------------------------------------
// Materiales e inventario
// ---------------------------------------------------------------------------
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

// ---------------------------------------------------------------------------
// Domicilio
// ---------------------------------------------------------------------------
export interface SolicitudDomicilio {
  id: number
  ordenId?: number
  tipo: 'RECOGIDA' | 'ENTREGA'
  estado: EstadoDomicilio
  direccion: string
  barrio?: string
  referencias?: string
  ventanaHoraria?: string
  fechaPreferida?: string
  whatsappUrl: string
}

// ---------------------------------------------------------------------------
// Calendario
// ---------------------------------------------------------------------------
export interface EventoCalendario {
  ordenId: number
  titulo: string
  clienteNombre: string
  inicio: string
  fin: string
  prioridad: Prioridad
  estado: EstadoOrden
}

// ---------------------------------------------------------------------------
// Chat
// ---------------------------------------------------------------------------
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

// ---------------------------------------------------------------------------
// Noticias y tienda
// ---------------------------------------------------------------------------
export interface Noticia {
  id: number
  titulo: string
  texto: string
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

// ---------------------------------------------------------------------------
// Reseñas
// ---------------------------------------------------------------------------
export interface Resena {
  id: number
  ordenId: number
  calificacion: number
  comentario?: string
  fecha: string
}

// ---------------------------------------------------------------------------
// Notificaciones
// ---------------------------------------------------------------------------
export interface Notificacion {
  id: number
  tipo: string
  titulo: string
  mensaje: string
  enlaceInterno?: string
  leida: boolean
  fecha: string
}

// ---------------------------------------------------------------------------
// Configuración del taller y catálogo
// ---------------------------------------------------------------------------
export interface ConfiguracionTaller {
  tarifaHora: number
  margenPorcentaje: number
  horasPorDia: number
  horaInicio: string
  horaFin: string
  diasLaborales: string[]
  telefonoWhatsapp: string
  mensajeriaNombre: string
  mensajeriaWhatsapp: string
  garantiaDiasPorDefecto: number
}

export interface ServicioCatalogo {
  id: number
  tipoDispositivo: TipoDispositivo
  marca: string
  modelo?: string
  problema: string
  horasEstimadas: number
  materiales: { materialId: number; cantidad: number }[]
  activo: boolean
}

export interface TecnicoPendiente {
  id: number
  nombres: string
  apellidos: string
  email: string
  nombreTaller: string
  verificacion: Verificacion
  certificadoUrl: string
  fechaCarga: string
}

// ---------------------------------------------------------------------------
// Health check (legado, se conserva por compatibilidad)
// ---------------------------------------------------------------------------
export interface HealthStatus {
  status: string
  service: string
  timestamp: string
}
