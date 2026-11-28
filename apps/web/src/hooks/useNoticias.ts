import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { noticiasService } from '@/services/noticiasService'
import type { NoticiaRequest } from '@/types'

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

export function useGuardarNoticia() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, data }: { id?: number; data: NoticiaRequest }) =>
      id ? noticiasService.actualizar(id, data) : noticiasService.crear(data),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['noticias'] }),
  })
}

export function useEliminarNoticia() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: noticiasService.eliminar,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['noticias'] }),
  })
}
