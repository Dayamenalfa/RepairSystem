import { http } from '@/lib/http'
import type { ResumenEstadisticas } from '@/types'

export const estadisticasService = {
  resumen: () => http.get<ResumenEstadisticas>('/estadisticas/resumen').then((r) => r.data),
}
