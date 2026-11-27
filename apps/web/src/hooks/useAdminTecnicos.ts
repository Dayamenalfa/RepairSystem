import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { adminService } from '@/services/adminService'
import type { Verificacion } from '@/types'

export function useTecnicosAdmin(verificacion: Verificacion, page: number, size = 10) {
  return useQuery({
    queryKey: ['admin', 'tecnicos', verificacion, page, size],
    queryFn: () => adminService.listarTecnicos({ verificacion, page, size }),
    placeholderData: keepPreviousData,
  })
}

export function useDecidirTecnico() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({
      id,
      decision,
      motivo,
    }: {
      id: number
      decision: 'APROBADO' | 'RECHAZADO'
      motivo?: string
    }) => adminService.decidir(id, { decision, motivo }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['admin', 'tecnicos'] }),
  })
}
