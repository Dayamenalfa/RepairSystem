import { useQuery } from '@tanstack/react-query'
import { tallerService } from '@/services/tallerService'

export function useConfiguracionTaller() {
  return useQuery({
    queryKey: ['taller', 'configuracion'],
    queryFn: tallerService.configuracion,
    staleTime: 5 * 60 * 1000,
  })
}
