import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { cotizacionesService } from '@/services/cotizacionesService'
import type { AjustarCotizacionRequest, CrearCotizacionRequest } from '@/types'

export function useOpcionesCatalogo() {
  return useQuery({
    queryKey: ['catalogo', 'opciones'],
    queryFn: cotizacionesService.opciones,
    staleTime: 5 * 60 * 1000,
  })
}

export function useCotizaciones(page = 0, size = 10, estado?: string) {
  return useQuery({
    queryKey: ['cotizaciones', page, size, estado],
    queryFn: () => cotizacionesService.listar({ page, size, estado }),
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

export function useAjustarCotizacion() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: AjustarCotizacionRequest }) =>
      cotizacionesService.ajustar(id, data),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['cotizaciones'] }),
  })
}
