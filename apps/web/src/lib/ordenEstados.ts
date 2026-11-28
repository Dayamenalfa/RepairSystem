import type { EstadoOrden, GrupoEstado, Prioridad } from '@/types'

// Reglas de estado de una orden (contrato-api.md, "Órdenes de reparación").
// Se usan en la pantalla del técnico y en los datos de prueba.

export const ESTADOS_ORDEN: EstadoOrden[] = [
  'RECIBIDO',
  'EN_DIAGNOSTICO',
  'ESPERANDO_APROBACION',
  'EN_REPARACION',
  'REPARADO',
  'ENTREGADO',
  'CANCELADO',
]

export const ESTADO_LABEL: Record<EstadoOrden, string> = {
  RECIBIDO: 'Recibido',
  EN_DIAGNOSTICO: 'En diagnóstico',
  ESPERANDO_APROBACION: 'Esperando aprobación',
  EN_REPARACION: 'En reparación',
  REPARADO: 'Reparado',
  ENTREGADO: 'Entregado',
  CANCELADO: 'Cancelado',
}

export const TRANSICIONES: Record<EstadoOrden, EstadoOrden[]> = {
  RECIBIDO: ['EN_DIAGNOSTICO', 'CANCELADO'],
  EN_DIAGNOSTICO: ['ESPERANDO_APROBACION', 'EN_REPARACION', 'CANCELADO'],
  ESPERANDO_APROBACION: ['EN_REPARACION', 'CANCELADO'],
  EN_REPARACION: ['REPARADO', 'CANCELADO'],
  REPARADO: ['ENTREGADO', 'CANCELADO'],
  ENTREGADO: [],
  CANCELADO: [],
}

export const GRUPO_DE: Record<EstadoOrden, GrupoEstado> = {
  RECIBIDO: 'NO_INICIADA',
  EN_DIAGNOSTICO: 'EN_PROCESO',
  ESPERANDO_APROBACION: 'EN_PROCESO',
  EN_REPARACION: 'EN_PROCESO',
  REPARADO: 'TERMINADA',
  ENTREGADO: 'TERMINADA',
  CANCELADO: 'CANCELADA',
}

export const PROGRESO_DE: Record<EstadoOrden, number> = {
  RECIBIDO: 10,
  EN_DIAGNOSTICO: 25,
  ESPERANDO_APROBACION: 40,
  EN_REPARACION: 65,
  REPARADO: 90,
  ENTREGADO: 100,
  CANCELADO: 0,
}

export const PRIORIDADES: Prioridad[] = ['BAJA', 'NORMAL', 'ALTA', 'URGENTE']

export const PRIORIDAD_LABEL: Record<Prioridad, string> = {
  BAJA: 'Baja',
  NORMAL: 'Normal',
  ALTA: 'Alta',
  URGENTE: 'Urgente',
}

// Una orden entregada o cancelada ya no admite cambios de costos ni materiales.
export function ordenCerrada(estado: EstadoOrden): boolean {
  return estado === 'ENTREGADO' || estado === 'CANCELADO'
}
