import { cn } from '@/lib/cn'

type AvatarSize = 'sm' | 'md' | 'lg'

const sizeMap: Record<AvatarSize, string> = {
  sm: 'h-8 w-8 text-xs',
  md: 'h-10 w-10 text-body-sm',
  lg: 'h-14 w-14 text-heading',
}

interface AvatarProps {
  nombres: string
  apellidos?: string
  size?: AvatarSize
  className?: string
}

export function Avatar({ nombres, apellidos, size = 'md', className }: AvatarProps) {
  const initials = `${nombres.charAt(0)}${apellidos?.charAt(0) ?? ''}`.toUpperCase()
  return (
    <span
      aria-hidden="true"
      className={cn(
        'inline-flex items-center justify-center rounded-full bg-carbon font-medium text-canvas',
        sizeMap[size],
        className,
      )}
    >
      {initials}
    </span>
  )
}
