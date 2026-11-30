import { z } from 'zod'

export const dispositivoSchema = z.object({
  tipo: z.enum(['CELULAR', 'PORTATIL', 'TABLET', 'CONSOLA', 'TELEVISOR', 'CONTROL', 'OTRO']),
  marca: z.string().min(1, 'La marca es obligatoria').max(50, 'Máximo 50 caracteres'),
  modelo: z.string().min(1, 'El modelo es obligatorio').max(80, 'Máximo 80 caracteres'),
  serial: z.string().max(80, 'Máximo 80 caracteres').optional().or(z.literal('')),
  descripcion: z.string().max(300, 'Máximo 300 caracteres').optional().or(z.literal('')),
})
export type DispositivoFormValues = z.infer<typeof dispositivoSchema>

export const resenaSchema = z.object({
  calificacion: z.number().min(1, 'Selecciona una calificación').max(5),
  comentario: z.string().max(500, 'Máximo 500 caracteres').optional().or(z.literal('')),
})
export type ResenaFormValues = z.infer<typeof resenaSchema>

// ─── Técnico (H6) ─────────────────────────────────────────────────
// Los números se escriben en cajas de texto y se convierten al enviar.
const numeroTexto = (opts: { min?: number; max?: number; entero?: boolean; requerido?: boolean }) =>
  z.string().refine(
    (v) => {
      if (v.trim() === '') return !opts.requerido
      const n = Number(v)
      if (Number.isNaN(n)) return false
      if (opts.entero && !Number.isInteger(n)) return false
      if (opts.min !== undefined && n < opts.min) return false
      if (opts.max !== undefined && n > opts.max) return false
      return true
    },
    { message: 'Ingresa un número válido' },
  )

export const recepcionSchema = z.object({
  clienteId: z.string().min(1, 'Selecciona un cliente'),
  dispositivoId: z.string().min(1, 'Selecciona el dispositivo'),
  fallaReportada: z
    .string()
    .trim()
    .min(5, 'Describe la falla (mínimo 5 caracteres)')
    .max(500, 'Máximo 500 caracteres'),
  prioridad: z.enum(['BAJA', 'NORMAL', 'ALTA', 'URGENTE']),
  horasEstimadas: numeroTexto({ min: 0, max: 500 }),
})
export type RecepcionFormValues = z.infer<typeof recepcionSchema>

export const cambiarEstadoSchema = z.object({
  diagnostico: z.string().max(500, 'Máximo 500 caracteres'),
  nota: z.string().max(300, 'Máximo 300 caracteres'),
})
export type CambiarEstadoFormValues = z.infer<typeof cambiarEstadoSchema>

export const costosSchema = z.object({
  horasEstimadas: numeroTexto({ min: 0, max: 500, requerido: true }),
  costoManoObra: numeroTexto({ min: 0, requerido: true }),
})
export type CostosFormValues = z.infer<typeof costosSchema>

export const materialUsadoSchema = z.object({
  materialId: z.string().min(1, 'Selecciona un material'),
  cantidad: numeroTexto({ min: 1, entero: true, requerido: true }),
})
export type MaterialUsadoFormValues = z.infer<typeof materialUsadoSchema>

export const pagoSchema = z.object({
  monto: numeroTexto({ min: 1, requerido: true }),
  metodo: z.enum(['EFECTIVO', 'TRANSFERENCIA']),
  notas: z.string().max(200, 'Máximo 200 caracteres'),
})
export type PagoFormValues = z.infer<typeof pagoSchema>

export const fotoSchema = z.object({
  momento: z.enum(['RECEPCION', 'PROCESO', 'ENTREGA']),
  descripcion: z.string().max(200, 'Máximo 200 caracteres'),
})
export type FotoFormValues = z.infer<typeof fotoSchema>

export const rechazoTecnicoSchema = z.object({
  motivo: z
    .string()
    .trim()
    .min(5, 'Indica el motivo del rechazo (mínimo 5 caracteres)')
    .max(300, 'Máximo 300 caracteres'),
})
export type RechazoTecnicoFormValues = z.infer<typeof rechazoTecnicoSchema>

// ─── Cliente II (H5) ──────────────────────────────────────────────
export const cotizacionSchema = z.object({
  dispositivoId: z.string(), // '' = otro equipo (se escribe)
  tipoDispositivo: z.string(),
  marca: z.string().max(50, 'Máximo 50 caracteres'),
  modelo: z.string().max(80, 'Máximo 80 caracteres'),
  problema: z.string().trim().min(3, 'Indica el problema').max(200, 'Máximo 200 caracteres'),
  descripcion: z.string().max(500, 'Máximo 500 caracteres'),
})
export type CotizacionFormValues = z.infer<typeof cotizacionSchema>

const hoy = () => new Date().toISOString().slice(0, 10)

export const domicilioSchema = z.object({
  tipo: z.enum(['RECOGIDA', 'ENTREGA']),
  ordenId: z.string(),
  direccion: z
    .string()
    .trim()
    .min(5, 'Escribe la dirección completa')
    .max(200, 'Máximo 200 caracteres'),
  barrio: z.string().max(80, 'Máximo 80 caracteres'),
  referencias: z.string().max(200, 'Máximo 200 caracteres'),
  ventanaHoraria: z.string().max(50, 'Máximo 50 caracteres'),
  fechaPreferida: z
    .string()
    .refine((v) => v === '' || v >= hoy(), 'La fecha no puede ser anterior a hoy'),
})
export type DomicilioFormValues = z.infer<typeof domicilioSchema>

export const cancelarDomicilioSchema = z.object({
  motivo: z.string().trim().min(3, 'Indica el motivo').max(200, 'Máximo 200 caracteres'),
})
export type CancelarDomicilioFormValues = z.infer<typeof cancelarDomicilioSchema>

export const mensajeSchema = z.object({
  texto: z.string().trim().min(1, 'Escribe un mensaje').max(2000, 'Máximo 2000 caracteres'),
})
export type MensajeFormValues = z.infer<typeof mensajeSchema>

// ─── Técnico II (H7) ──────────────────────────────────────────────
export const materialSchema = z.object({
  nombre: z.string().trim().min(2, 'Escribe el nombre').max(100, 'Máximo 100 caracteres'),
  categoria: z.string().trim().min(2, 'Escribe la categoría').max(60, 'Máximo 60 caracteres'),
  unidad: z.string().max(20, 'Máximo 20 caracteres'),
  costoUnitario: numeroTexto({ min: 0, requerido: true }),
  stock: numeroTexto({ min: 0, entero: true }),
  stockMinimo: numeroTexto({ min: 0, entero: true, requerido: true }),
  activo: z.boolean(),
})
export type MaterialFormValues = z.infer<typeof materialSchema>

export const compraSchema = z.object({
  cantidad: numeroTexto({ min: 1, entero: true, requerido: true }),
  costoTotal: numeroTexto({ min: 1, requerido: true }),
  notas: z.string().max(200, 'Máximo 200 caracteres'),
})
export type CompraFormValues = z.infer<typeof compraSchema>

export const servicioSchema = z.object({
  tipoDispositivo: z.enum([
    'CELULAR',
    'PORTATIL',
    'TABLET',
    'CONSOLA',
    'TELEVISOR',
    'CONTROL',
    'OTRO',
  ]),
  marca: z.string().trim().min(2, 'Escribe la marca').max(50, 'Máximo 50 caracteres'),
  modelo: z.string().max(80, 'Máximo 80 caracteres'),
  problema: z.string().trim().min(3, 'Describe el problema').max(200, 'Máximo 200 caracteres'),
  horasEstimadas: numeroTexto({ min: 0.5, max: 500, requerido: true }),
  materiales: z.array(
    z.object({
      materialId: z.string().min(1, 'Elige un material'),
      cantidad: numeroTexto({ min: 1, entero: true, requerido: true }),
    }),
  ),
  activo: z.boolean(),
})
export type ServicioFormValues = z.infer<typeof servicioSchema>

const telefono = z
  .string()
  .refine((v) => v === '' || /^\+?\d{10,15}$/.test(v), 'Entre 10 y 15 dígitos (con + opcional)')

export const configuracionSchema = z
  .object({
    tarifaHora: numeroTexto({ min: 0, requerido: true }),
    margenPorcentaje: numeroTexto({ min: 0, max: 500, requerido: true }),
    horasPorDia: numeroTexto({ min: 1, max: 24, requerido: true }),
    horaInicio: z.string().regex(/^\d{2}:\d{2}$/, 'Elige la hora de inicio'),
    horaFin: z.string().regex(/^\d{2}:\d{2}$/, 'Elige la hora de fin'),
    diasLaborales: z.array(z.string()).min(1, 'Elige al menos un día'),
    telefonoWhatsapp: telefono,
    mensajeriaNombre: z.string().max(80, 'Máximo 80 caracteres'),
    mensajeriaWhatsapp: telefono,
    direccionTaller: z.string().max(200, 'Máximo 200 caracteres'),
    garantiaDiasPorDefecto: numeroTexto({ min: 0, max: 365, entero: true, requerido: true }),
  })
  .superRefine((v, ctx) => {
    if (v.horaInicio >= v.horaFin) {
      ctx.addIssue({ code: 'custom', path: ['horaFin'], message: 'Debe ser posterior al inicio' })
      return
    }
    const minutos = (h: string) => Number(h.slice(0, 2)) * 60 + Number(h.slice(3, 5))
    if (Number(v.horasPorDia) * 60 > minutos(v.horaFin) - minutos(v.horaInicio)) {
      ctx.addIssue({
        code: 'custom',
        path: ['horasPorDia'],
        message: 'Las horas por día no caben en la jornada',
      })
    }
  })
export type ConfiguracionFormValues = z.infer<typeof configuracionSchema>

const urlOpcional = z
  .string()
  .refine(
    (v) => v.trim() === '' || /^https?:\/\/\S+$/.test(v.trim()),
    'Debe empezar por http:// o https://',
  )

export const noticiaSchema = z.object({
  titulo: z.string().trim().min(3, 'Mínimo 3 caracteres').max(150, 'Máximo 150 caracteres'),
  texto: z.string().trim().min(1, 'Escribe el texto').max(1000, 'Máximo 1000 caracteres'),
  tipo: z.enum(['PROMOCION', 'NOVEDAD', 'AVISO', 'CONSEJO']),
  enlace: urlOpcional,
  imagenUrl: urlOpcional,
  vigenteHasta: z
    .string()
    .refine(
      (v) => v === '' || v > new Date().toISOString().slice(0, 10),
      'Debe ser una fecha futura',
    ),
})
export type NoticiaFormValues = z.infer<typeof noticiaSchema>

export const enlaceTiendaSchema = z.object({
  marca: z.string().trim().min(2, 'Escribe la marca').max(50, 'Máximo 50 caracteres'),
  modelo: z.string().max(80, 'Máximo 80 caracteres'),
  categoria: z.enum([
    'CONTROLES',
    'CABLES',
    'CABEZALES',
    'KITS_LIMPIEZA',
    'PANTALLAS',
    'BATERIAS',
    'OTROS',
  ]),
  nombre: z.string().trim().min(2, 'Escribe el nombre').max(120, 'Máximo 120 caracteres'),
  url: z
    .string()
    .trim()
    .regex(/^https?:\/\/\S+$/, 'Debe empezar por http:// o https:// y no llevar espacios'),
  tienda: z.string().trim().min(2, 'Escribe la tienda').max(80, 'Máximo 80 caracteres'),
})
export type EnlaceTiendaFormValues = z.infer<typeof enlaceTiendaSchema>

export const ajusteCotizacionSchema = z.object({
  horasEstimadas: numeroTexto({ min: 0.5, max: 500, requerido: true }),
  costoMateriales: numeroTexto({ min: 0, requerido: true }),
  costoManoObra: numeroTexto({ min: 0 }), // vacío = horas × tarifa
  margenPorcentaje: numeroTexto({ min: 0, max: 500, requerido: true }),
})
export type AjusteCotizacionFormValues = z.infer<typeof ajusteCotizacionSchema>
