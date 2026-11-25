import type { ReactNode } from 'react'
import { cn } from '@/lib/cn'

interface EmptyStateProps {
  icon?: ReactNode
  title: string
  description?: string
  action?: ReactNode
  className?: string
  borderless?: boolean
}

export function EmptyState({
  icon,
  title,
  description,
  action,
  className,
  borderless = false,
}: EmptyStateProps) {
  return (
    <div
      className={cn(
        'flex flex-col items-center gap-3 px-6 py-section text-center',
        !borderless && 'border border-concrete bg-canvas',
        className,
      )}
    >
      {icon && <div className="text-ash">{icon}</div>}
      <h3 className="text-body font-bold text-carbon">{title}</h3>
      {description && <p className="max-w-md text-body-sm text-ash">{description}</p>}
      {action && <div className="mt-2">{action}</div>}
    </div>
  )
}
