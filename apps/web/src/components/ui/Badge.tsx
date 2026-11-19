import type { ReactNode } from 'react'
import { cn } from '@/lib/cn'
import type {
  EstadoCotizacion,
  EstadoDomicilio,
  EstadoOrden,
  EstadoUsuario,
  GrupoEstado,
  Prioridad,
} from '@/types'

type BadgeVariant = 'neutral' | 'success' | 'warning' | 'danger' | 'info'

const variantClasses: Record<BadgeVariant, string> = {
  neutral: 'border-concrete bg-fog text-carbon',
  success: 'border-status-success bg-status-success-bg text-status-success',
  warning: 'border-status-warning bg-status-warning-bg text-status-warning',
  danger: 'border-status-danger bg-status-danger-bg text-status-danger',
  info: 'border-status-info bg-status-info-bg text-status-info',
}

interface BadgeProps {
  variant?: BadgeVariant
  children: ReactNode
  className?: string
}

export function Badge({ variant = 'neutral', children, className }: BadgeProps) {
  return (
    <span
      className={cn(
        'inline-flex items-center border px-2 py-0.5 text-xs font-medium',
        variantClasses[variant],
        className,
      )}
    >
      {children}
    </span>
  )
}

// --- Orden ---

export const estadoOrdenVariant: Record<EstadoOrden, BadgeVariant> = {
  RECIBIDO: 'neutral',
  EN_DIAGNOSTICO: 'info',
  ESPERANDO_APROBACION: 'warning',
  EN_REPARACION: 'info',
  REPARADO: 'success',
  ENTREGADO: 'success',
  CANCELADO: 'danger',
}

const estadoOrdenLabel: Record<EstadoOrden, string> = {
  RECIBIDO: 'Recibido',
  EN_DIAGNOSTICO: 'En diagnóstico',
  ESPERANDO_APROBACION: 'Esperando aprobación',
  EN_REPARACION: 'En reparación',
  REPARADO: 'Reparado',
  ENTREGADO: 'Entregado',
  CANCELADO: 'Cancelado',
}

export function OrderStatusBadge({ estado }: { estado: EstadoOrden }) {
  return <Badge variant={estadoOrdenVariant[estado]}>{estadoOrdenLabel[estado]}</Badge>
}

// --- Prioridad ---

export const prioridadVariant: Record<Prioridad, BadgeVariant> = {
  BAJA: 'neutral',
  NORMAL: 'neutral',
  ALTA: 'warning',
  URGENTE: 'danger',
}

const prioridadLabel: Record<Prioridad, string> = {
  BAJA: 'Baja',
  NORMAL: 'Normal',
  ALTA: 'Alta',
  URGENTE: 'Urgente',
}

export function PriorityBadge({ prioridad }: { prioridad: Prioridad }) {
  return <Badge variant={prioridadVariant[prioridad]}>{prioridadLabel[prioridad]}</Badge>
}

// --- Grupo (útil para filtros y tablas) ---

export const grupoEstadoLabel: Record<GrupoEstado, string> = {
  NO_INICIADA: 'No iniciada',
  EN_PROCESO: 'En proceso',
  TERMINADA: 'Terminada',
  CANCELADA: 'Cancelada',
}

// --- Stock ---

export function StockBadge({ stock, stockMinimo }: { stock: number; stockMinimo: number }) {
  if (stock === 0) return <Badge variant="danger">Sin stock</Badge>
  if (stock <= stockMinimo) return <Badge variant="warning">Stock bajo</Badge>
  return <Badge variant="success">Disponible</Badge>
}

// --- Cotización ---

export const cotizacionVariant: Record<EstadoCotizacion, BadgeVariant> = {
  PENDIENTE_REVISION: 'warning',
  COTIZADA: 'info',
  APROBADA: 'success',
  RECHAZADA: 'danger',
  VENCIDA: 'neutral',
}

const cotizacionLabel: Record<EstadoCotizacion, string> = {
  PENDIENTE_REVISION: 'Pendiente de revisión',
  COTIZADA: 'Cotizada',
  APROBADA: 'Aprobada',
  RECHAZADA: 'Rechazada',
  VENCIDA: 'Vencida',
}

export function CotizacionStatusBadge({ estado }: { estado: EstadoCotizacion }) {
  return <Badge variant={cotizacionVariant[estado]}>{cotizacionLabel[estado]}</Badge>
}

// --- Domicilio ---

export const domicilioVariant: Record<EstadoDomicilio, BadgeVariant> = {
  PENDIENTE: 'warning',
  CONFIRMADA: 'info',
  RECOGIDA: 'success',
  ENTREGADA: 'success',
  CANCELADA: 'danger',
}

const domicilioLabel: Record<EstadoDomicilio, string> = {
  PENDIENTE: 'Pendiente',
  CONFIRMADA: 'Confirmada',
  RECOGIDA: 'Recogida',
  ENTREGADA: 'Entregada',
  CANCELADA: 'Cancelada',
}

export function DomicilioStatusBadge({ estado }: { estado: EstadoDomicilio }) {
  return <Badge variant={domicilioVariant[estado]}>{domicilioLabel[estado]}</Badge>
}

// --- Usuario (para /admin/tecnicos en H8) ---

export const estadoUsuarioVariant: Record<EstadoUsuario, BadgeVariant> = {
  ACTIVO: 'success',
  PENDIENTE: 'warning',
  RECHAZADO: 'danger',
  INACTIVO: 'neutral',
  BLOQUEADO: 'danger',
}
