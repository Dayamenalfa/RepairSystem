import { http } from '@/lib/http'
import type { Conversacion, Mensaje, Page } from '@/types'

export const chatService = {
  conversaciones: () => http.get<Conversacion[]>('/chat/conversaciones').then((r) => r.data),
  abrirConCliente: (clienteId: number) =>
    http.post<Conversacion>('/chat/conversaciones', { clienteId }).then((r) => r.data),
  mensajes: (id: number, params?: { page?: number; size?: number }) =>
    http.get<Page<Mensaje>>(`/chat/conversaciones/${id}/mensajes`, { params }).then((r) => r.data),
  enviar: (id: number, texto: string) =>
    http.post<Mensaje>(`/chat/conversaciones/${id}/mensajes`, { texto }).then((r) => r.data),
  marcarLeido: (id: number) => http.patch(`/chat/conversaciones/${id}/leido`, {}),
}
