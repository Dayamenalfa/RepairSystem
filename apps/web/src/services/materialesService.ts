import { http } from '@/lib/http'
import type { Material, Page } from '@/types'

export const materialesService = {
  listar: (params?: { q?: string; page?: number; size?: number }) =>
    http.get<Page<Material>>('/materiales', { params }).then((r) => r.data),
}
