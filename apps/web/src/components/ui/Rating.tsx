import { useState } from 'react'
import { Star } from 'lucide-react'
import { cn } from '@/lib/cn'

type RatingSize = 'sm' | 'md'

const sizeMap: Record<RatingSize, number> = { sm: 14, md: 20 }

interface RatingProps {
  value: number
  onChange?: (value: number) => void
  max?: number
  size?: RatingSize
  className?: string
}

export function Rating({ value, onChange, max = 5, size = 'md', className }: RatingProps) {
  const [hovered, setHovered] = useState<number | null>(null)
  const display = hovered ?? value
  const interactive = typeof onChange === 'function'

  return (
    <div
      className={cn('flex items-center gap-1', className)}
      role={interactive ? 'radiogroup' : undefined}
      aria-label={`${value} de ${max} estrellas`}
    >
      {Array.from({ length: max }).map((_, i) => {
        const filled = i < display
        const star = (
          <Star
            size={sizeMap[size]}
            className={cn(filled ? 'fill-carbon text-carbon' : 'text-ash')}
            aria-hidden="true"
          />
        )
        if (!interactive) return <span key={i}>{star}</span>
        return (
          <button
            key={i}
            type="button"
            role="radio"
            aria-checked={i + 1 === value}
            aria-label={`${i + 1} estrella${i === 0 ? '' : 's'}`}
            onMouseEnter={() => setHovered(i + 1)}
            onMouseLeave={() => setHovered(null)}
            onClick={() => onChange(i + 1)}
            className="focus:outline-none"
          >
            {star}
          </button>
        )
      })}
    </div>
  )
}
