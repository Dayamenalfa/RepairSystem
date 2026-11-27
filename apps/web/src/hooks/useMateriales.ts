import { useQuery } from '@tanstack/react-query'
import { materialesService } from '@/services/materialesService'

export function useMateriales(q = '', size = 100) {
  return useQuery({
    queryKey: ['materiales', q, size],
    queryFn: () => materialesService.listar({ q: q || undefined, size }),
  })
}
