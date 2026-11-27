import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { tallerService } from '@/services/tallerService'
import type { ConfiguracionTaller } from '@/types'

export function useConfiguracionTaller() {
  return useQuery({
    queryKey: ['taller', 'configuracion'],
    queryFn: tallerService.configuracion,
    staleTime: 5 * 60 * 1000,
  })
}

export function useGuardarConfiguracion() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (data: ConfiguracionTaller) => tallerService.guardarConfiguracion(data),
    onSuccess: (data) => {
      queryClient.setQueryData(['taller', 'configuracion'], data)
      // La agenda y las cotizaciones dependen de estos datos.
      queryClient.invalidateQueries({ queryKey: ['calendario'] })
    },
  })
}
