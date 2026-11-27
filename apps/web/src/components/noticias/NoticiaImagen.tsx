import { useState } from 'react'
import { Image as ImageIcon } from 'lucide-react'
import { imagenDeNoticia } from '@/lib/noticias'
import { cn } from '@/lib/cn'
import type { Noticia } from '@/types'

interface Props {
  noticia: Noticia
  className?: string
}

export function NoticiaImagen({ noticia, className }: Props) {
  const [error, setError] = useState(false)
  const src = imagenDeNoticia(noticia)

  if (error || !src) {
    return (
      <div
        className={cn(
          'flex aspect-video w-full items-center justify-center bg-accent-light',
          className,
        )}
      >
        <ImageIcon size={32} className="text-accent" />
      </div>
    )
  }

  return (
    <img
      src={src}
      alt={noticia.titulo}
      loading="lazy"
      onError={() => setError(true)}
      className={cn('aspect-video w-full object-cover', className)}
    />
  )
}
