import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { chatService } from '@/services/chatService'

// El chat no usa WebSocket: se consulta cada pocos segundos (contrato, "Chat").
const CADA_5_SEGUNDOS = 5000

export function useConversaciones() {
  return useQuery({
    queryKey: ['chat', 'conversaciones'],
    queryFn: chatService.conversaciones,
    refetchInterval: CADA_5_SEGUNDOS,
    retry: false,
  })
}

export function useMensajes(conversacionId: number | null) {
  return useQuery({
    queryKey: ['chat', 'mensajes', conversacionId],
    queryFn: () => chatService.mensajes(conversacionId as number, { size: 50 }),
    enabled: conversacionId !== null,
    refetchInterval: CADA_5_SEGUNDOS,
  })
}

export function useEnviarMensaje(conversacionId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (texto: string) => chatService.enviar(conversacionId, texto),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['chat', 'mensajes', conversacionId] })
      queryClient.invalidateQueries({ queryKey: ['chat', 'conversaciones'] })
    },
  })
}

export function useMarcarLeido(conversacionId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: () => chatService.marcarLeido(conversacionId),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['chat', 'conversaciones'] }),
  })
}
