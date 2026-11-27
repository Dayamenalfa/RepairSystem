import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { notificacionesService } from '@/services/notificacionesService'

export function useNotificaciones(page = 0) {
  return useQuery({
    queryKey: ['notificaciones', page],
    queryFn: () => notificacionesService.listar({ page, size: 10 }),
  })
}

export function useContadorNotificaciones() {
  return useQuery({
    queryKey: ['notificaciones', 'contador'],
    queryFn: () => notificacionesService.listar({ soloNoLeidas: true, size: 1 }),
    select: (data) => data.totalElements,
  })
}

export function useMarcarLeida() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: notificacionesService.marcarLeida,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['notificaciones'] }),
  })
}

export function useMarcarTodasLeidas() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: notificacionesService.marcarTodasLeidas,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['notificaciones'] }),
  })
}
