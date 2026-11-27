import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { noticiasService } from '@/services/noticiasService'

export function useNoticias() {
  return useQuery({
    queryKey: ['noticias'],
    queryFn: noticiasService.listar,
  })
}

export function useMarcarVistaNoticia() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: noticiasService.marcarVista,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['noticias'] }),
  })
}

export function useMarcarTodasNoticiasVistas() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: noticiasService.marcarTodasVistas,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['noticias'] }),
  })
}
