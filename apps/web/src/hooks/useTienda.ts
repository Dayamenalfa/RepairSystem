import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { tiendaService, type FiltrosTienda } from '@/services/tiendaService'
import type { EnlaceTiendaRequest } from '@/types'

export function useMarcasTienda() {
  return useQuery({ queryKey: ['tienda', 'marcas'], queryFn: tiendaService.marcas })
}

export function useEnlacesTienda(filtros: FiltrosTienda, enabled = true) {
  return useQuery({
    queryKey: ['tienda', 'enlaces', filtros],
    queryFn: () => tiendaService.enlaces(filtros),
    enabled,
  })
}

export function useGuardarEnlace() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, data }: { id?: number; data: EnlaceTiendaRequest }) =>
      id ? tiendaService.actualizar(id, data) : tiendaService.crear(data),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['tienda'] }),
  })
}

export function useEliminarEnlace() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: tiendaService.eliminar,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['tienda'] }),
  })
}
