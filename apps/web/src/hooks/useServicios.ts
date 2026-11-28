import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { serviciosService } from '@/services/serviciosService'
import type { ServicioRequest } from '@/types'

export function useServicios() {
  return useQuery({ queryKey: ['servicios'], queryFn: () => serviciosService.listar(true) })
}

function useInvalidar() {
  const queryClient = useQueryClient()
  return () => {
    queryClient.invalidateQueries({ queryKey: ['servicios'] })
    queryClient.invalidateQueries({ queryKey: ['catalogo'] })
  }
}

export function useGuardarServicio() {
  const invalidar = useInvalidar()
  return useMutation({
    mutationFn: ({ id, data }: { id?: number; data: ServicioRequest }) =>
      id ? serviciosService.actualizar(id, data) : serviciosService.crear(data),
    onSuccess: invalidar,
  })
}

export function useDesactivarServicio() {
  const invalidar = useInvalidar()
  return useMutation({ mutationFn: serviciosService.desactivar, onSuccess: invalidar })
}
