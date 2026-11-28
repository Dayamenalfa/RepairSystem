import { useEffect, useState } from 'react'
import { ArrowLeft } from 'lucide-react'
import { Button, EmptyState, Skeleton } from '@/components/ui'
import { ChatPanel } from '@/components/chat/ChatPanel'
import { useConversaciones } from '@/hooks/useChat'
import { formatFechaHora } from '@/lib/formatters'
import { cn } from '@/lib/cn'

export function TecnicoChatPage() {
  const { data, isPending, isError } = useConversaciones()
  const [elegida, setElegida] = useState<number | null>(null)

  // En pantallas grandes se abre sola la primera conversación.
  useEffect(() => {
    if (elegida === null && data?.length && window.matchMedia('(min-width: 768px)').matches)
      setElegida(data[0].id)
  }, [data, elegida])

  const actual = data?.find((c) => c.id === elegida)

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-heading">Chat con clientes</h1>
        <p className="mt-1 text-body-sm text-ash">
          Los mensajes se actualizan solos cada 5 segundos.
        </p>
      </div>

      {isPending ? (
        <Skeleton className="h-96 w-full" />
      ) : isError ? (
        <EmptyState title="Error al cargar" description="No pudimos obtener las conversaciones." />
      ) : !data.length ? (
        <EmptyState
          title="Sin conversaciones"
          description="Cuando un cliente te escriba desde su chat aparecerá aquí."
        />
      ) : (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-[280px_1fr]">
          <ul className={cn('space-y-2', actual && 'hidden md:block')} aria-label="Conversaciones">
            {data.map((c) => (
              <li key={c.id}>
                <button
                  type="button"
                  onClick={() => setElegida(c.id)}
                  aria-current={c.id === elegida}
                  className={cn(
                    'w-full border p-3 text-left',
                    c.id === elegida
                      ? 'border-carbon bg-fog'
                      : 'border-concrete hover:border-carbon',
                  )}
                >
                  <div className="flex items-center justify-between gap-2">
                    <span className="truncate font-bold text-carbon">{c.clienteNombre}</span>
                    {c.noLeidos > 0 && (
                      <span className="min-w-5 bg-accent px-1.5 text-center text-xs font-bold text-canvas">
                        {c.noLeidos}
                        <span className="sr-only"> sin leer</span>
                      </span>
                    )}
                  </div>
                  <p className="mt-1 truncate text-xs text-ash">
                    {c.ultimoMensaje ?? 'Sin mensajes'}
                  </p>
                  {c.fecha && <p className="text-[11px] text-ash">{formatFechaHora(c.fecha)}</p>}
                </button>
              </li>
            ))}
          </ul>

          <div className={cn(!actual && 'hidden md:block')}>
            {actual ? (
              <div className="space-y-3">
                <div className="flex items-center gap-3">
                  <Button
                    variant="secondary"
                    size="sm"
                    className="md:hidden"
                    leftIcon={<ArrowLeft size={14} />}
                    onClick={() => setElegida(null)}
                  >
                    Volver
                  </Button>
                  <p className="font-bold text-carbon">{actual.clienteNombre}</p>
                </div>
                <ChatPanel
                  key={actual.id}
                  conversacionId={actual.id}
                  miRol="TECNICO"
                  noLeidos={actual.noLeidos}
                />
              </div>
            ) : (
              <EmptyState
                title="Elige una conversación"
                description="Selecciona un cliente de la lista."
              />
            )}
          </div>
        </div>
      )}
    </div>
  )
}
