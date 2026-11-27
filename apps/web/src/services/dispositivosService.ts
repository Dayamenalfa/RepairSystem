import { http } from '@/lib/http'
import type { Dispositivo, TipoDispositivo } from '@/types'

export interface CrearDispositivoRequest {
  tipo: TipoDispositivo
  marca: string
  modelo: string
  serial?: string
  descripcion?: string
}

export const dispositivosService = {
  listar: () => http.get<Dispositivo[]>('/dispositivos').then((r) => r.data),
  crear: (data: CrearDispositivoRequest) =>
    http.post<Dispositivo>('/dispositivos', data).then((r) => r.data),
  actualizar: (id: number, data: CrearDispositivoRequest) =>
    http.put<Dispositivo>(`/dispositivos/${id}`, data).then((r) => r.data),
  eliminar: (id: number) => http.delete(`/dispositivos/${id}`),
}
