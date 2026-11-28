import { http } from '@/lib/http'
import type { ServicioCatalogo, ServicioRequest } from '@/types'

export const serviciosService = {
  listar: (incluirInactivos = true) =>
    http
      .get<ServicioCatalogo[]>('/servicios', { params: { incluirInactivos } })
      .then((r) => r.data),
  crear: (data: ServicioRequest) =>
    http.post<ServicioCatalogo>('/servicios', data).then((r) => r.data),
  actualizar: (id: number, data: ServicioRequest) =>
    http.put<ServicioCatalogo>(`/servicios/${id}`, data).then((r) => r.data),
  desactivar: (id: number) => http.delete(`/servicios/${id}`),
}
