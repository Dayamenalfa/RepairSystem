import { Alert, EmptyState, Skeleton } from '@/components/ui'
import { ChatPanel } from '@/components/chat/ChatPanel'
import { useConversaciones } from '@/hooks/useChat'

export function ClienteChatPage() {
  const { data, isPending, isError } = useConversaciones()
  const conversacion = data?.[0]

  return (
    <div className="max-w-3xl space-y-6">
      <div>
        <h1 className="text-heading">Chat con el técnico</h1>
        <p className="mt-1 text-body-sm text-ash">
          Escríbele al taller para resolver dudas. Los mensajes se actualizan solos cada pocos
          segundos.
        </p>
      </div>

      {isPending ? (
        <Skeleton className="h-96 w-full" />
      ) : isError ? (
        <EmptyState
          title="El chat aún no está disponible"
          description="El taller todavía no tiene un técnico aprobado. Vuelve a intentarlo pronto."
        />
      ) : !conversacion ? (
        <Alert variant="info">No pudimos abrir la conversación.</Alert>
      ) : (
        <ChatPanel
          conversacionId={conversacion.id}
          miRol="CLIENTE"
          noLeidos={conversacion.noLeidos}
        />
      )}
    </div>
  )
}
