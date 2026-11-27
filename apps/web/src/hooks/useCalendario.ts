import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { calendarioService } from '@/services/calendarioService'

export function useCalendario(desde: string, hasta: string) {
  return useQuery({
    queryKey: ['calendario', desde, hasta],
    queryFn: () => calendarioService.listar(desde, hasta),
    placeholderData: keepPreviousData,
  })
}
