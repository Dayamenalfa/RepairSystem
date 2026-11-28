import { http } from '@/lib/http'
import type { EventoCalendario } from '@/types'

export const calendarioService = {
  listar: (desde: string, hasta: string) =>
    http.get<EventoCalendario[]>('/calendario', { params: { desde, hasta } }).then((r) => r.data),
}
