import { http } from '@/lib/http'
import type {
  AjustarCostosRequest,
  CambiarEstadoRequest,
  CrearOrdenRequest,
  FotoOrden,
  MaterialUsado,
  Orden,
  OrdenDetalle,
  Page,
  PagoRequest,
  PagosOrden,
  Prioridad,
  Resena,
  RespuestaOrdenRequest,
  UsarMaterialRequest,
} from '@/types'

export interface FiltrosOrden {
  grupo?: string
  estado?: string
  prioridad?: string
  clienteId?: number
  page?: number
  size?: number
}

export const ordenesService = {
  listar: (params?: FiltrosOrden) =>
    http.get<Page<Orden>>('/ordenes', { params }).then((r) => r.data),
  detalle: (id: number) => http.get<OrdenDetalle>(`/ordenes/${id}`).then((r) => r.data),
  crearResena: (id: number, data: { calificacion: number; comentario?: string }) =>
    http.post<Resena>(`/ordenes/${id}/resena`, data).then((r) => r.data),

  responder: (id: number, data: RespuestaOrdenRequest) =>
    http.patch<OrdenDetalle>(`/ordenes/${id}/respuesta`, data).then((r) => r.data),

  // ─── Técnico ───
  crear: (data: CrearOrdenRequest) => http.post<OrdenDetalle>('/ordenes', data).then((r) => r.data),
  cambiarEstado: (id: number, data: CambiarEstadoRequest) =>
    http.patch<OrdenDetalle>(`/ordenes/${id}/estado`, data).then((r) => r.data),
  cambiarPrioridad: (id: number, prioridad: Prioridad) =>
    http.patch<OrdenDetalle>(`/ordenes/${id}/prioridad`, { prioridad }).then((r) => r.data),
  ajustarCostos: (id: number, data: AjustarCostosRequest) =>
    http.patch<OrdenDetalle>(`/ordenes/${id}/costos`, data).then((r) => r.data),
  usarMaterial: (id: number, data: UsarMaterialRequest) =>
    http.post<MaterialUsado>(`/ordenes/${id}/materiales`, data).then((r) => r.data),
  registrarPago: (id: number, data: PagoRequest) =>
    http.post<PagosOrden>(`/ordenes/${id}/pagos`, data).then((r) => r.data),
  subirFoto: (
    id: number,
    data: { archivo: File; momento: FotoOrden['momento']; descripcion?: string },
  ) => {
    const form = new FormData()
    form.append('archivo', data.archivo)
    form.append('momento', data.momento)
    if (data.descripcion) form.append('descripcion', data.descripcion)
    return http.post<FotoOrden>(`/ordenes/${id}/fotos`, form).then((r) => r.data)
  },
}
