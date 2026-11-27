import { http } from '@/lib/http'
import type { EnlaceTienda, EnlaceTiendaRequest, MarcaTienda } from '@/types'

export interface FiltrosTienda {
  marca?: string
  modelo?: string
  categoria?: string
  q?: string
}

export const tiendaService = {
  marcas: () => http.get<MarcaTienda[]>('/tienda/marcas').then((r) => r.data),
  enlaces: (params?: FiltrosTienda) =>
    http.get<EnlaceTienda[]>('/tienda/enlaces', { params }).then((r) => r.data),
  crear: (data: EnlaceTiendaRequest) =>
    http.post<EnlaceTienda>('/tienda/enlaces', data).then((r) => r.data),
  actualizar: (id: number, data: EnlaceTiendaRequest) =>
    http.put<EnlaceTienda>(`/tienda/enlaces/${id}`, data).then((r) => r.data),
  eliminar: (id: number) => http.delete(`/tienda/enlaces/${id}`),
}
