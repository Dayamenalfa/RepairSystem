import type { ReactNode } from 'react'
import { AlertTriangle, CheckCircle, Info, X, XCircle } from 'lucide-react'
import { cn } from '@/lib/cn'

type AlertVariant = 'info' | 'success' | 'warning' | 'danger'

interface AlertProps {
  variant?: AlertVariant
  title?: string
  children: ReactNode
  onClose?: () => void
  className?: string
}

const variantStyles: Record<AlertVariant, { container: string; icon: ReactNode }> = {
  info: {
    container: 'bg-status-info-bg text-status-info border-status-info',
    icon: <Info size={20} />,
  },
  success: {
    container: 'bg-status-success-bg text-status-success border-status-success',
    icon: <CheckCircle size={20} />,
  },
  warning: {
    container: 'bg-status-warning-bg text-status-warning border-status-warning',
    icon: <AlertTriangle size={20} />,
  },
  danger: {
    container: 'bg-status-danger-bg text-status-danger border-status-danger',
    icon: <XCircle size={20} />,
  },
}

export function Alert({ variant = 'info', title, children, onClose, className }: AlertProps) {
  const styles = variantStyles[variant]
  return (
    <div
      className={cn('flex items-start gap-3 border p-4', styles.container, className)}
      role="alert"
    >
      <div className="mt-0.5 shrink-0">{styles.icon}</div>
      <div className="flex-1">
        {title && <h4 className="text-body-sm font-bold">{title}</h4>}
        <div className={cn('text-body-sm', title && 'mt-1')}>{children}</div>
      </div>
      {onClose && (
        <button
          type="button"
          onClick={onClose}
          className="shrink-0 hover:opacity-80 focus-visible:outline-current"
          aria-label="Cerrar alerta"
        >
          <X size={20} />
        </button>
      )}
    </div>
  )
}
