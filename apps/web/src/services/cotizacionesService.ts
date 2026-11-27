import { http } from '@/lib/http'
import type {
  AjustarCotizacionRequest,
  Cotizacion,
  CrearCotizacionRequest,
  OpcionesCatalogo,
  Page,
} from '@/types'

export const cotizacionesService = {
  opciones: () => http.get<OpcionesCatalogo>('/catalogo/opciones').then((r) => r.data),
  listar: (params?: { estado?: string; page?: number; size?: number }) =>
    http.get<Page<Cotizacion>>('/cotizaciones', { params }).then((r) => r.data),
  crear: (data: CrearCotizacionRequest) =>
    http.post<Cotizacion>('/cotizaciones', data).then((r) => r.data),
  responder: (id: number, accion: 'APROBAR' | 'RECHAZAR') =>
    http.patch<Cotizacion>(`/cotizaciones/${id}/respuesta`, { accion }).then((r) => r.data),
  ajustar: (id: number, data: AjustarCotizacionRequest) =>
    http.patch<Cotizacion>(`/cotizaciones/${id}`, data).then((r) => r.data),
}
