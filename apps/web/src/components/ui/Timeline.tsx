import { Check } from 'lucide-react'
import type { PasoLineaTiempo } from '@/types'
import { formatDateTime } from '@/lib/format'
import { cn } from '@/lib/cn'
import { OrderStatusBadge } from './Badge'

interface TimelineProps {
  pasos: PasoLineaTiempo[]
  className?: string
}

export function Timeline({ pasos, className }: TimelineProps) {
  return (
    <ol className={cn('flex flex-col', className)}>
      {pasos.map((paso, i) => {
        const isLast = i === pasos.length - 1
        return (
          <li key={`${paso.estado}-${paso.fecha}`} className="relative flex gap-4 pb-6">
            {!isLast && (
              <span className="absolute left-3 top-6 h-full w-px bg-concrete" aria-hidden="true" />
            )}
            <span
              className={cn(
                'relative z-10 flex h-6 w-6 shrink-0 items-center justify-center rounded-full',
                isLast ? 'bg-carbon text-canvas' : 'border border-concrete bg-canvas text-ash',
              )}
            >
              <Check size={14} />
            </span>
            <div className="flex flex-col gap-1">
              <div className="flex flex-wrap items-center gap-2">
                <OrderStatusBadge estado={paso.estado} />
                <span className="text-xs text-ash">{formatDateTime(paso.fecha)}</span>
              </div>
              {paso.nota && <p className="text-body-sm text-carbon">{paso.nota}</p>}
            </div>
          </li>
        )
      })}
    </ol>
  )
}
