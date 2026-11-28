import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { estadisticasService } from '@/services/estadisticasService'
import type { PeriodoEstadistica } from '@/types'

export function useResumenEstadisticas() {
  return useQuery({
    queryKey: ['estadisticas', 'resumen'],
    queryFn: estadisticasService.resumen,
  })
}

export function useCargaTrabajo(periodo: PeriodoEstadistica) {
  return useQuery({
    queryKey: ['estadisticas', 'carga', periodo],
    queryFn: () => estadisticasService.cargaTrabajo(periodo),
    placeholderData: keepPreviousData,
  })
}

export function useProyectos() {
  return useQuery({
    queryKey: ['estadisticas', 'proyectos'],
    queryFn: estadisticasService.proyectos,
  })
}

export function useSatisfaccion() {
  return useQuery({
    queryKey: ['estadisticas', 'satisfaccion'],
    queryFn: estadisticasService.satisfaccion,
  })
}

export function useFinanzas(periodo: PeriodoEstadistica) {
  return useQuery({
    queryKey: ['estadisticas', 'finanzas', periodo],
    queryFn: () => estadisticasService.finanzas(periodo),
    placeholderData: keepPreviousData,
  })
}

export function useResenasTaller() {
  return useQuery({ queryKey: ['resenas'], queryFn: estadisticasService.resenas })
}
