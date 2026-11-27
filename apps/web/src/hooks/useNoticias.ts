import { useQuery } from '@tanstack/react-query'
import { noticiasService } from '@/services/noticiasService'

export function useNoticias() {
  return useQuery({
    queryKey: ['noticias'],
    queryFn: noticiasService.listar,
  })
}
