import { http } from '@/lib/http'
import type { HealthStatus } from '@/types'

export const healthService = {
  get: () => http.get<HealthStatus>('/health').then((r) => r.data),
}
