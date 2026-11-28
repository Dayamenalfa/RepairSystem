import { http } from '@/lib/http'
import type { Noticia, NoticiaRequest } from '@/types'

export const noticiasService = {
  listar: () => http.get<Noticia[]>('/noticias').then((r) => r.data),
  marcarVista: (id: number) => http.patch(`/noticias/${id}/vista`, {}),
  marcarTodasVistas: () => http.patch('/noticias/vistas', {}),
  crear: (data: NoticiaRequest) => http.post<Noticia>('/noticias', data).then((r) => r.data),
  actualizar: (id: number, data: NoticiaRequest) =>
    http.put<Noticia>(`/noticias/${id}`, data).then((r) => r.data),
  eliminar: (id: number) => http.delete(`/noticias/${id}`),
}
