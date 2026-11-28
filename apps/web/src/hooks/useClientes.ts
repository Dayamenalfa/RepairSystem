import { useQuery } from '@tanstack/react-query'
import { clientesService } from '@/services/clientesService'

export function useClientes(q: string, size = 50) {
  return useQuery({
    queryKey: ['clientes', q, size],
    queryFn: () => clientesService.buscar({ q: q || undefined, size }),
  })
}

export function useDispositivosDeCliente(clienteId: number | null) {
  return useQuery({
    queryKey: ['dispositivos', 'cliente', clienteId],
    queryFn: () => clientesService.dispositivosDe(clienteId as number),
    enabled: clienteId !== null,
  })
}
