import type { HTMLAttributes, ReactNode } from 'react'
import { cn } from '@/lib/cn'

type CardPadding = 'none' | 'sm' | 'md' | 'lg'

const paddingMap: Record<CardPadding, string> = {
  none: '',
  sm: 'p-3',
  md: 'p-6',
  lg: 'p-8',
}

interface CardProps extends HTMLAttributes<HTMLDivElement> {
  children: ReactNode
  padding?: CardPadding
}

export function Card({ children, padding = 'md', className, ...props }: CardProps) {
  return (
    <div
      className={cn('border border-concrete bg-canvas', paddingMap[padding], className)}
      {...props}
    >
      {children}
    </div>
  )
}
