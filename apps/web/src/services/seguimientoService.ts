import { http } from '@/lib/http'
import type { Seguimiento } from '@/types'

export const seguimientoService = {
  consultar: (codigo: string) =>
    http.get<Seguimiento>(`/seguimiento/${codigo}`).then((r) => r.data),
}
