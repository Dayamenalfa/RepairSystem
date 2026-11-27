import { useQuery } from '@tanstack/react-query'
import { seguimientoService } from '@/services/seguimientoService'

export function useSeguimiento(codigo: string) {
  return useQuery({
    queryKey: ['seguimiento', codigo],
    queryFn: () => seguimientoService.consultar(codigo),
    enabled: !!codigo,
    retry: false, // 404 no se reintenta
  })
}
