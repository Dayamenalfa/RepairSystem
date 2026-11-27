import { http } from '@/lib/http'
import type { Notificacion, Page } from '@/types'

export const notificacionesService = {
  listar: (params: { page?: number; size?: number; soloNoLeidas?: boolean }) =>
    http.get<Page<Notificacion>>('/notificaciones', { params }).then((r) => r.data),
  marcarLeida: (id: number) =>
    http.patch<Notificacion>(`/notificaciones/${id}/leida`, {}).then((r) => r.data),
  marcarTodasLeidas: () => http.patch('/notificaciones/leidas', {}),
}
