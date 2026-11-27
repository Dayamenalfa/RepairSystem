import { http } from '@/lib/http'
import type {
  CambiarEstadoDomicilioRequest,
  CrearDomicilioRequest,
  Page,
  SolicitudDomicilio,
} from '@/types'

export const domiciliosService = {
  listar: (params?: { estado?: string; page?: number; size?: number }) =>
    http.get<Page<SolicitudDomicilio>>('/domicilios', { params }).then((r) => r.data),
  crear: (data: CrearDomicilioRequest) =>
    http.post<SolicitudDomicilio>('/domicilios', data).then((r) => r.data),
  cambiarEstado: (id: number, data: CambiarEstadoDomicilioRequest) =>
    http.patch<SolicitudDomicilio>(`/domicilios/${id}/estado`, data).then((r) => r.data),
}
