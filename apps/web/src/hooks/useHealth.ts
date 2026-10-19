import { useQuery } from '@tanstack/react-query'
import { healthService } from '@/services/healthService'

export function useHealth() {
  return useQuery({
    queryKey: ['health'],
    queryFn: () => healthService.get(),
  })
}
