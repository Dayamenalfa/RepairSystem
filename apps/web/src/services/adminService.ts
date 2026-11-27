import { http } from '@/lib/http'
import type { Page, TecnicoPendiente, Verificacion } from '@/types'

export const adminService = {
  listarTecnicos: (params?: { verificacion?: Verificacion; page?: number; size?: number }) =>
    http.get<Page<TecnicoPendiente>>('/admin/tecnicos', { params }).then((r) => r.data),
  decidir: (id: number, data: { decision: 'APROBADO' | 'RECHAZADO'; motivo?: string }) =>
    http.patch<TecnicoPendiente>(`/admin/tecnicos/${id}/verificacion`, data).then((r) => r.data),
  // El certificado exige el token, así que se descarga como archivo y se abre desde el navegador.
  certificado: (id: number) =>
    http
      .get<Blob>(`/admin/tecnicos/${id}/certificado`, { responseType: 'blob' })
      .then((r) => r.data),
}
