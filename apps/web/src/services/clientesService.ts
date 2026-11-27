import { http } from '@/lib/http'
import type { ClienteResumen, Dispositivo, Page } from '@/types'

export const clientesService = {
  buscar: (params?: { q?: string; page?: number; size?: number }) =>
    http.get<Page<ClienteResumen>>('/clientes', { params }).then((r) => r.data),
  dispositivosDe: (clienteId: number) =>
    http.get<Dispositivo[]>('/dispositivos', { params: { clienteId } }).then((r) => r.data),
}
