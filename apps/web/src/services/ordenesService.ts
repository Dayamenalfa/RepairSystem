import { http } from '@/lib/http'
import type { Orden, OrdenDetalle, Page, Resena } from '@/types'

export interface FiltrosOrden {
  grupo?: string
  estado?: string
  page?: number
  size?: number
}

export const ordenesService = {
  listar: (params?: FiltrosOrden) =>
    http.get<Page<Orden>>('/ordenes', { params }).then((r) => r.data),
  detalle: (id: number) => http.get<OrdenDetalle>(`/ordenes/${id}`).then((r) => r.data),
  crearResena: (id: number, data: { calificacion: number; comentario?: string }) =>
    http.post<Resena>(`/ordenes/${id}/resena`, data).then((r) => r.data),
}
