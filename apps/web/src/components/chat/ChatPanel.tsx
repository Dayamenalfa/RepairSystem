import { useEffect, useMemo, useRef } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Send } from 'lucide-react'
import { Alert, Button, Skeleton } from '@/components/ui'
import { useEnviarMensaje, useMarcarLeido, useMensajes } from '@/hooks/useChat'
import { formatFechaHora } from '@/lib/formatters'
import { mensajeError } from '@/lib/errores'
import { mensajeSchema, type MensajeFormValues } from '@/lib/schemas'
import { cn } from '@/lib/cn'
import type { Rol } from '@/types'

interface Props {
  conversacionId: number
  /** Rol de quien está viendo el chat: sus mensajes van a la derecha. */
  miRol: Extract<Rol, 'CLIENTE' | 'TECNICO'>
  noLeidos: number
}

export function ChatPanel({ conversacionId, miRol, noLeidos }: Props) {
  const { data, isPending, isError } = useMensajes(conversacionId)
  const enviar = useEnviarMensaje(conversacionId)
  const marcarLeido = useMarcarLeido(conversacionId)
  const fin = useRef<HTMLDivElement>(null)
  const ultimoVisto = useRef<number | null>(null)
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<MensajeFormValues>({
    resolver: zodResolver(mensajeSchema),
    defaultValues: { texto: '' },
  })

  // El servidor entrega los más nuevos primero; en pantalla van de más viejo a más nuevo.
  const mensajes = useMemo(() => [...(data?.content ?? [])].reverse(), [data])
  const ultimoId = mensajes.at(-1)?.id ?? null

  useEffect(() => {
    if (ultimoId !== null && ultimoId !== ultimoVisto.current) {
      ultimoVisto.current = ultimoId
      fin.current?.scrollIntoView({ block: 'end' })
    }
  }, [ultimoId])

  // Al abrir la conversación (o al llegar mensajes nuevos) se marcan como leídos.
  const { mutate: marcar } = marcarLeido
  useEffect(() => {
    if (noLeidos > 0) marcar()
  }, [noLeidos, marcar])

  const onSubmit = (v: MensajeFormValues) =>
    enviar.mutate(v.texto.trim(), { onSuccess: () => reset({ texto: '' }) })

  return (
    <div className="flex h-[70vh] min-h-[420px] flex-col border border-concrete bg-canvas">
      <div
        className="flex-1 space-y-3 overflow-y-auto p-4"
        role="log"
        aria-live="polite"
        aria-label="Mensajes"
      >
        {isPending ? (
          <Skeleton className="h-24 w-full" />
        ) : isError ? (
          <Alert variant="danger">No pudimos cargar los mensajes.</Alert>
        ) : mensajes.length === 0 ? (
          <p className="py-10 text-center text-body-sm text-ash">
            Todavía no hay mensajes. Escribe el primero.
          </p>
        ) : (
          mensajes.map((m) => {
            const mio = m.remitenteRol === miRol
            return (
              <div key={m.id} className={cn('flex', mio ? 'justify-end' : 'justify-start')}>
                <div
                  className={cn(
                    'max-w-[85%] border px-3 py-2 sm:max-w-[70%]',
                    mio
                      ? 'border-carbon bg-carbon text-canvas'
                      : 'border-concrete bg-fog text-carbon',
                  )}
                >
                  <p className="whitespace-pre-wrap break-words text-body-sm">{m.texto}</p>
                  <p className={cn('mt-1 text-[11px]', mio ? 'text-concrete' : 'text-ash')}>
                    {mio ? 'Tú' : m.remitenteRol === 'TECNICO' ? 'Técnico' : 'Cliente'} ·{' '}
                    {formatFechaHora(m.fecha)}
                  </p>
                </div>
              </div>
            )
          })
        )}
        <div ref={fin} />
      </div>

      <form
        onSubmit={handleSubmit(onSubmit)}
        className="space-y-2 border-t border-concrete p-3"
        noValidate
      >
        {enviar.isError && <Alert variant="danger">{mensajeError(enviar.error)}</Alert>}
        <div className="flex items-end gap-2">
          <div className="flex-1">
            <label htmlFor="chat-texto" className="sr-only">
              Escribe tu mensaje
            </label>
            <textarea
              id="chat-texto"
              rows={2}
              placeholder="Escribe tu mensaje…"
              aria-invalid={!!errors.texto}
              className="w-full resize-none border border-concrete bg-canvas px-3 py-2 text-body-sm text-carbon placeholder:text-ash focus:border-accent focus:outline-none focus-visible:ring-2 focus-visible:ring-accent"
              {...register('texto')}
              onKeyDown={(e) => {
                if (e.key === 'Enter' && !e.shiftKey) {
                  e.preventDefault()
                  void handleSubmit(onSubmit)()
                }
              }}
            />
            {errors.texto && (
              <p className="mt-1 text-xs text-status-danger">{errors.texto.message}</p>
            )}
          </div>
          <Button type="submit" loading={enviar.isPending} leftIcon={<Send size={16} />}>
            Enviar
          </Button>
        </div>
        <p className="text-[11px] text-ash">Enter envía · Shift + Enter hace un salto de línea</p>
      </form>
    </div>
  )
}
