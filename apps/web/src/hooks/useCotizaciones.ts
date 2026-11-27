import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { cotizacionesService } from '@/services/cotizacionesService'
import type { CrearCotizacionRequest } from '@/types'

export function useOpcionesCatalogo() {
  return useQuery({
    queryKey: ['catalogo', 'opciones'],
    queryFn: cotizacionesService.opciones,
    staleTime: 5 * 60 * 1000,
  })
}

export function useCotizaciones(page = 0, size = 10) {
  return useQuery({
    queryKey: ['cotizaciones', page, size],
    queryFn: () => cotizacionesService.listar({ page, size }),
    placeholderData: keepPreviousData,
  })
}

export function useCrearCotizacion() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (data: CrearCotizacionRequest) => cotizacionesService.crear(data),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['cotizaciones'] }),
  })
}

export function useResponderCotizacion() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, accion }: { id: number; accion: 'APROBAR' | 'RECHAZAR' }) =>
      cotizacionesService.responder(id, accion),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['cotizaciones'] })
      queryClient.invalidateQueries({ queryKey: ['ordenes'] })
      queryClient.invalidateQueries({ queryKey: ['dispositivos'] })
    },
  })
}
