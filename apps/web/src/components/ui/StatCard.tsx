import type { ReactNode } from 'react'
import { cn } from '@/lib/cn'

type StatTone = 'neutral' | 'success' | 'warning' | 'danger' | 'info'

const toneClasses: Record<StatTone, string> = {
  neutral: 'text-carbon',
  success: 'text-status-success',
  warning: 'text-status-warning',
  danger: 'text-status-danger',
  info: 'text-status-info',
}

interface StatCardProps {
  label: string
  value: ReactNode
  helper?: string
  icon?: ReactNode
  tone?: StatTone
  className?: string
}

export function StatCard({
  label,
  value,
  helper,
  icon,
  tone = 'neutral',
  className,
}: StatCardProps) {
  return (
    <div className={cn('border border-concrete bg-canvas p-6', className)}>
      <div className="flex items-start justify-between gap-2">
        <p className="text-body-sm text-ash">{label}</p>
        {icon && <span className="text-ash">{icon}</span>}
      </div>
      <p className={cn('mt-2 text-heading', toneClasses[tone])}>{value}</p>
      {helper && <p className="mt-1 text-xs text-ash">{helper}</p>}
    </div>
  )
}
