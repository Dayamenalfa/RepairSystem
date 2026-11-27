import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { dispositivosService, type CrearDispositivoRequest } from '@/services/dispositivosService'

export function useDispositivos() {
  return useQuery({
    queryKey: ['dispositivos'],
    queryFn: dispositivosService.listar,
  })
}

export function useCrearDispositivo() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (data: CrearDispositivoRequest) => dispositivosService.crear(data),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['dispositivos'] }),
  })
}

export function useActualizarDispositivo() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: CrearDispositivoRequest }) =>
      dispositivosService.actualizar(id, data),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['dispositivos'] }),
  })
}

export function useEliminarDispositivo() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) => dispositivosService.eliminar(id),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['dispositivos'] }),
  })
}
