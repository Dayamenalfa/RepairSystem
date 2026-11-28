import { http } from '@/lib/http'
import type { ConfiguracionTaller } from '@/types'

export const tallerService = {
  configuracion: () => http.get<ConfiguracionTaller>('/taller/configuracion').then((r) => r.data),
  guardarConfiguracion: (data: ConfiguracionTaller) =>
    http.put<ConfiguracionTaller>('/taller/configuracion', data).then((r) => r.data),
}
