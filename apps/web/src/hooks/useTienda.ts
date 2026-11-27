import { useQuery } from '@tanstack/react-query'
import { tiendaService, type FiltrosTienda } from '@/services/tiendaService'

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
