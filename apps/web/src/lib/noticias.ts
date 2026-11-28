import type { Noticia } from '@/types'

export const FOTOS_POR_TIPO = {
  PROMOCION: 4,
  NOVEDAD: 4,
  AVISO: 4,
  CONSEJO: 4,
}

export function imagenDeNoticia(noticia: Noticia): string {
  if (noticia.imagenUrl) {
    return noticia.imagenUrl
  }
  const tipo = noticia.tipo ?? 'NOVEDAD'
  const maxFotos = FOTOS_POR_TIPO[tipo] || 1
  // Usa el ID para que la imagen sea consistente
  const index = 1 + (noticia.id % maxFotos)
  return `/img/noticias/${tipo.toLowerCase()}/${index}.jpg`
}
