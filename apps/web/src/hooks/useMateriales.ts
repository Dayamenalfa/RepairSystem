import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { materialesService } from '@/services/materialesService'
import type { CompraRequest, MaterialRequest } from '@/types'

export function useMateriales(q = '', size = 100) {
  return useQuery({
    queryKey: ['materiales', q, size],
    queryFn: () => materialesService.listar({ q: q || undefined, size }),
    placeholderData: keepPreviousData,
  })
}

export function useAlertasMateriales() {
  return useQuery({ queryKey: ['materiales', 'alertas'], queryFn: materialesService.alertas })
}

export function useGuardarMaterial() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, data }: { id?: number; data: MaterialRequest }) =>
      id ? materialesService.actualizar(id, data) : materialesService.crear(data),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['materiales'] }),
  })
}

export function useComprarMaterial() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: CompraRequest }) =>
      materialesService.comprar(id, data),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['materiales'] }),
  })
}
