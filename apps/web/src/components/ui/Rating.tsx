import { useState } from 'react'
import { Star, StarHalf } from 'lucide-react'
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

  if (!interactive) {
    return (
      <div
        className={cn('flex items-center gap-1', className)}
        aria-label={`${value} de ${max} estrellas`}
      >
        <div className="flex items-center">
          {Array.from({ length: max }).map((_, i) => {
            if (display >= i + 1) {
              return (
                <Star
                  key={i}
                  size={sizeMap[size]}
                  className="fill-carbon text-carbon"
                  aria-hidden="true"
                />
              )
            }
            if (display > i && display < i + 1) {
              return (
                <StarHalf
                  key={i}
                  size={sizeMap[size]}
                  className="fill-carbon text-carbon"
                  aria-hidden="true"
                />
              )
            }
            return <Star key={i} size={sizeMap[size]} className="text-ash" aria-hidden="true" />
          })}
        </div>
        <span className="ml-1 text-body-sm text-ash">({value.toString().replace('.', ',')})</span>
      </div>
    )
  }

  return (
    <div
      className={cn('flex items-center gap-1', className)}
      role="radiogroup"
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
            className="focus:outline-none focus-visible:outline-carbon"
          >
            {star}
          </button>
        )
      })}
    </div>
  )
}
