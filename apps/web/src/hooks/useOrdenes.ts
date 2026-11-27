import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ordenesService, type FiltrosOrden } from '@/services/ordenesService'
import type {
  AjustarCostosRequest,
  CambiarEstadoRequest,
  CrearOrdenRequest,
  FotoOrden,
  PagoRequest,
  Prioridad,
  RespuestaOrdenRequest,
  UsarMaterialRequest,
} from '@/types'

export function useOrdenes(params?: FiltrosOrden) {
  return useQuery({
    queryKey: ['ordenes', params],
    queryFn: () => ordenesService.listar(params),
    placeholderData: keepPreviousData,
  })
}

export function useOrdenDetalle(id: number) {
  return useQuery({
    queryKey: ['ordenes', id],
    queryFn: () => ordenesService.detalle(id),
    enabled: !!id,
  })
}

export function useCrearResena(ordenId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (data: { calificacion: number; comentario?: string }) =>
      ordenesService.crearResena(ordenId, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['ordenes', ordenId] })
      queryClient.invalidateQueries({ queryKey: ['ordenes'] })
    },
  })
}

// Cualquier cambio en una orden mueve la agenda, las estadísticas y las listas.
function useRefrescarOrdenes() {
  const queryClient = useQueryClient()
  return () => {
    queryClient.invalidateQueries({ queryKey: ['ordenes'] })
    queryClient.invalidateQueries({ queryKey: ['calendario'] })
    queryClient.invalidateQueries({ queryKey: ['estadisticas'] })
  }
}

export function useResponderOrden(ordenId: number) {
  const refrescar = useRefrescarOrdenes()
  return useMutation({
    mutationFn: (data: RespuestaOrdenRequest) => ordenesService.responder(ordenId, data),
    onSuccess: refrescar,
  })
}

export function useCrearOrden() {
  const refrescar = useRefrescarOrdenes()
  return useMutation({
    mutationFn: (data: CrearOrdenRequest) => ordenesService.crear(data),
    onSuccess: refrescar,
  })
}

export function useCambiarEstado(ordenId: number) {
  const refrescar = useRefrescarOrdenes()
  return useMutation({
    mutationFn: (data: CambiarEstadoRequest) => ordenesService.cambiarEstado(ordenId, data),
    onSuccess: refrescar,
  })
}

export function useCambiarPrioridad(ordenId: number) {
  const refrescar = useRefrescarOrdenes()
  return useMutation({
    mutationFn: (prioridad: Prioridad) => ordenesService.cambiarPrioridad(ordenId, prioridad),
    onSuccess: refrescar,
  })
}

export function useAjustarCostos(ordenId: number) {
  const refrescar = useRefrescarOrdenes()
  return useMutation({
    mutationFn: (data: AjustarCostosRequest) => ordenesService.ajustarCostos(ordenId, data),
    onSuccess: refrescar,
  })
}

export function useUsarMaterial(ordenId: number) {
  const queryClient = useQueryClient()
  const refrescar = useRefrescarOrdenes()
  return useMutation({
    mutationFn: (data: UsarMaterialRequest) => ordenesService.usarMaterial(ordenId, data),
    onSuccess: () => {
      refrescar()
      queryClient.invalidateQueries({ queryKey: ['materiales'] })
    },
  })
}

export function useRegistrarPago(ordenId: number) {
  const refrescar = useRefrescarOrdenes()
  return useMutation({
    mutationFn: (data: PagoRequest) => ordenesService.registrarPago(ordenId, data),
    onSuccess: refrescar,
  })
}

export function useSubirFoto(ordenId: number) {
  const refrescar = useRefrescarOrdenes()
  return useMutation({
    mutationFn: (data: { archivo: File; momento: FotoOrden['momento']; descripcion?: string }) =>
      ordenesService.subirFoto(ordenId, data),
    onSuccess: refrescar,
  })
}
