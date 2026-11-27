import { http } from '@/lib/http'
import type { Notificacion, Page, PreferenciaNotificacion } from '@/types'

export const notificacionesService = {
  listar: (params: { page?: number; size?: number; soloNoLeidas?: boolean }) =>
    http.get<Page<Notificacion>>('/notificaciones', { params }).then((r) => r.data),
  marcarLeida: (id: number) =>
    http.patch<Notificacion>(`/notificaciones/${id}/leida`, {}).then((r) => r.data),
  marcarTodasLeidas: () => http.patch('/notificaciones/leidas', {}),
  preferencias: () =>
    http.get<PreferenciaNotificacion[]>('/notificaciones/preferencias').then((r) => r.data),
  guardarPreferencias: (data: PreferenciaNotificacion[]) =>
    http.put<PreferenciaNotificacion[]>('/notificaciones/preferencias', data).then((r) => r.data),
}
