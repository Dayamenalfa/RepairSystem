import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ordenesService, type FiltrosOrden } from '@/services/ordenesService'

export function useOrdenes(params?: FiltrosOrden) {
  return useQuery({
    queryKey: ['ordenes', params],
    queryFn: () => ordenesService.listar(params),
  })
}

export function useOrdenDetalle(id: number) {
  return useQuery({
    queryKey: ['ordenes', id],
    queryFn: () => ordenesService.detalle(id),
    enabled: !!id,
  })
}

export function useCrearResena(ordenId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (data: { calificacion: number; comentario?: string }) =>
      ordenesService.crearResena(ordenId, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['ordenes', ordenId] })
      queryClient.invalidateQueries({ queryKey: ['ordenes'] })
    },
  })
}
