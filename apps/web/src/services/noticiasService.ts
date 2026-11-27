import { http } from '@/lib/http'
import type { Noticia } from '@/types'

export const noticiasService = {
  listar: () => http.get<Noticia[]>('/noticias').then((r) => r.data),
}
