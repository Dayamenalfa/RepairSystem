import { format, parseISO } from 'date-fns'
import { es } from 'date-fns/locale'

export function formatCOP(valor: number | null | undefined): string {
  if (valor == null) return '$ 0'
  return new Intl.NumberFormat('es-CO', {
    style: 'currency',
    currency: 'COP',
    minimumFractionDigits: 0,
    maximumFractionDigits: 0,
  }).format(valor)
}

export function formatFecha(isoString: string | null | undefined): string {
  if (!isoString) return '—'
  return format(parseISO(isoString), "d 'de' MMMM, yyyy", { locale: es })
}

export function formatFechaHora(isoString: string | null | undefined): string {
  if (!isoString) return '—'
  return format(parseISO(isoString), "d 'de' MMMM, yyyy 'a las' h:mm a", { locale: es })
}
