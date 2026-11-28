import { http } from '@/lib/http'
import type {
  CargaTrabajo,
  Finanzas,
  PeriodoEstadistica,
  ProyectosEstadistica,
  ResenasResponse,
  ResumenEstadisticas,
  Satisfaccion,
} from '@/types'

export const estadisticasService = {
  resumen: () => http.get<ResumenEstadisticas>('/estadisticas/resumen').then((r) => r.data),
  cargaTrabajo: (periodo: PeriodoEstadistica) =>
    http
      .get<CargaTrabajo>('/estadisticas/carga-trabajo', { params: { periodo } })
      .then((r) => r.data),
  proyectos: () => http.get<ProyectosEstadistica>('/estadisticas/proyectos').then((r) => r.data),
  satisfaccion: () => http.get<Satisfaccion>('/estadisticas/satisfaccion').then((r) => r.data),
  finanzas: (periodo: PeriodoEstadistica) =>
    http.get<Finanzas>('/estadisticas/finanzas', { params: { periodo } }).then((r) => r.data),
  resenas: () => http.get<ResenasResponse>('/resenas').then((r) => r.data),
}
