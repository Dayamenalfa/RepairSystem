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
