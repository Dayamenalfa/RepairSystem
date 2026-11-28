import { http } from '@/lib/http'
import type { CompraMaterial, CompraRequest, Material, MaterialRequest, Page } from '@/types'

export const materialesService = {
  listar: (params?: { q?: string; page?: number; size?: number }) =>
    http.get<Page<Material>>('/materiales', { params }).then((r) => r.data),
  alertas: () => http.get<Material[]>('/materiales/alertas').then((r) => r.data),
  crear: (data: MaterialRequest) => http.post<Material>('/materiales', data).then((r) => r.data),
  actualizar: (id: number, data: MaterialRequest) =>
    http.put<Material>(`/materiales/${id}`, data).then((r) => r.data),
  comprar: (id: number, data: CompraRequest) =>
    http.post<CompraMaterial>(`/materiales/${id}/compras`, data).then((r) => r.data),
}
