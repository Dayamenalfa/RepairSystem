import { ExternalLink } from 'lucide-react'
import { NoticiaImagen } from './NoticiaImagen'
import { Badge } from '@/components/ui/Badge'
import { cn } from '@/lib/cn'
import type { Noticia } from '@/types'

interface Props {
  noticia: Noticia
  onClick?: () => void
  className?: string
}

export function NoticiaCard({ noticia, onClick, className }: Props) {
  const esNueva = noticia.nueva

  return (
    <article
      onClick={onClick}
      className={cn(
        'group flex flex-col bg-canvas transition-colors',
        esNueva ? 'border-2 border-accent' : 'border border-concrete',
        onClick && 'cursor-pointer hover:border-accent',
        className,
      )}
    >
      <div className="relative">
        <NoticiaImagen noticia={noticia} />
        {esNueva && (
          <div className="absolute left-3 top-3">
            <Badge variant="info" className="bg-accent text-canvas border-accent font-bold">
              Nueva
            </Badge>
          </div>
        )}
      </div>

      <div className="flex flex-1 flex-col p-5">
        <h3 className="text-body font-bold text-carbon mb-2 group-hover:text-accent transition-colors">
          {noticia.titulo}
        </h3>
        <p className="text-body-sm text-ash whitespace-pre-line flex-1">{noticia.texto}</p>

        {noticia.enlace && (
          <a
            href={noticia.enlace}
            target="_blank"
            rel="noopener noreferrer"
            className="mt-4 inline-flex items-center gap-1 text-body-sm font-bold text-accent hover:underline"
            onClick={(e) => e.stopPropagation()}
          >
            Ver más <ExternalLink size={14} />
          </a>
        )}
      </div>
    </article>
  )
}
