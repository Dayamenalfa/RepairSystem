import { http } from '@/lib/http'
import type { EnlaceTienda, MarcaTienda } from '@/types'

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
}
