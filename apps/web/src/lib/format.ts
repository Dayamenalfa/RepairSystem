import { format, parseISO } from 'date-fns'
import { es } from 'date-fns/locale'

export function formatCOP(value: number): string {
  return new Intl.NumberFormat('es-CO', {
    style: 'currency',
    currency: 'COP',
    maximumFractionDigits: 0,
  }).format(value)
}

export function formatDate(iso: string): string {
  return format(parseISO(iso), "d 'de' MMMM 'de' yyyy", { locale: es })
}

export function formatDateTime(iso: string): string {
  return format(parseISO(iso), 'd MMM yyyy, HH:mm', { locale: es })
}

export function formatShortDate(iso: string): string {
  return format(parseISO(iso), 'dd/MM/yyyy', { locale: es })
}
