import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { domiciliosService } from '@/services/domiciliosService'
import type { CambiarEstadoDomicilioRequest, CrearDomicilioRequest } from '@/types'

export function useDomicilios(page = 0, size = 10) {
  return useQuery({
    queryKey: ['domicilios', page, size],
    queryFn: () => domiciliosService.listar({ page, size }),
    placeholderData: keepPreviousData,
  })
}

export function useCrearDomicilio() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (data: CrearDomicilioRequest) => domiciliosService.crear(data),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['domicilios'] }),
  })
}

export function useCambiarEstadoDomicilio() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, ...data }: CambiarEstadoDomicilioRequest & { id: number }) =>
      domiciliosService.cambiarEstado(id, data),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['domicilios'] }),
  })
}
