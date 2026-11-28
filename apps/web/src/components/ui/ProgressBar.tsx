import { cn } from '@/lib/cn'

interface ProgressBarProps {
  value: number
  className?: string
  label?: string
}

export function ProgressBar({
  value,
  className,
  label = 'Progreso de la reparación',
}: ProgressBarProps) {
  const pct = Math.max(0, Math.min(100, value))
  return (
    <div className={cn('flex items-center gap-2', className)}>
      <div
        className="h-2 w-full min-w-16 border border-concrete bg-fog"
        role="progressbar"
        aria-label={label}
        aria-valuenow={pct}
        aria-valuemin={0}
        aria-valuemax={100}
      >
        <div className="h-full bg-accent" style={{ width: `${pct}%` }} />
      </div>
      <span className="w-9 text-right text-xs text-ash">{pct}%</span>
    </div>
  )
}
