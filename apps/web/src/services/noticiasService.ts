import { http } from '@/lib/http'
import type { Noticia } from '@/types'

export const noticiasService = {
  listar: () => http.get<Noticia[]>('/noticias').then((r) => r.data),
  marcarVista: (id: number) => http.patch(`/noticias/${id}/vista`, {}),
  marcarTodasVistas: () => http.patch('/noticias/vistas', {}),
}
