import { useQuery } from '@tanstack/react-query'
import { estadisticasService } from '@/services/estadisticasService'

export function useResumenEstadisticas() {
  return useQuery({
    queryKey: ['estadisticas', 'resumen'],
    queryFn: estadisticasService.resumen,
  })
}
