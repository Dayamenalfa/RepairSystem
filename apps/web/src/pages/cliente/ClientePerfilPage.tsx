import { useEffect, useState } from 'react'
import { Alert, Avatar, Button, Card, Checkbox, Field, Input, Skeleton } from '@/components/ui'
import { useAuth } from '@/contexts/AuthContext'
import { useGuardarPreferencias, usePreferenciasNotificacion } from '@/hooks/useNotificaciones'
import { mensajeError } from '@/lib/errores'
import type { CanalNotificacion, PreferenciaNotificacion } from '@/types'

const CANALES: { canal: CanalNotificacion; titulo: string; ayuda: string }[] = [
  { canal: 'APP', titulo: 'En la aplicación', ayuda: 'Avisos dentro de RepairSystem (campana).' },
  {
    canal: 'CORREO',
    titulo: 'Por correo',
    ayuda: 'Un correo cuando cambie el estado de tu orden.',
  },
  { canal: 'TELEGRAM', titulo: 'Por Telegram', ayuda: 'Un mensaje a tu chat de Telegram.' },
]

export function ClientePerfilPage() {
  const { usuario } = useAuth()
  const { data, isPending, isError } = usePreferenciasNotificacion()
  const guardar = useGuardarPreferencias()
  const [activos, setActivos] = useState<Record<CanalNotificacion, boolean>>({
    APP: true,
    CORREO: false,
    TELEGRAM: false,
  })
  const [chatId, setChatId] = useState('')
  const [errorChat, setErrorChat] = useState('')
  const [guardado, setGuardado] = useState(false)

  useEffect(() => {
    if (!data) return
    const siguiente = { APP: true, CORREO: false, TELEGRAM: false }
    for (const p of data) {
      siguiente[p.canal] = p.activo
      if (p.canal === 'TELEGRAM') setChatId(p.telegramChatId ?? '')
    }
    setActivos(siguiente)
  }, [data])

  const onGuardar = () => {
    if (activos.TELEGRAM && !chatId.trim()) {
      setErrorChat('Escribe tu ID de chat de Telegram para activar este canal')
      return
    }
    setErrorChat('')
    setGuardado(false)
    const payload: PreferenciaNotificacion[] = CANALES.map(({ canal }) => ({
      canal,
      activo: activos[canal],
      ...(canal === 'TELEGRAM' && chatId.trim() ? { telegramChatId: chatId.trim() } : {}),
    }))
    guardar.mutate(payload, { onSuccess: () => setGuardado(true) })
  }

  if (!usuario) return null

  return (
    <div className="max-w-2xl space-y-8">
      <h1 className="text-heading">Mi perfil</h1>

      <Card className="flex items-center gap-4">
        <Avatar nombres={usuario.nombres} apellidos={usuario.apellidos} size="lg" />
        <div className="min-w-0">
          <p className="truncate font-bold text-carbon">
            {usuario.nombres} {usuario.apellidos}
          </p>
          <p className="truncate text-body-sm text-ash">{usuario.email}</p>
        </div>
      </Card>

      <section className="space-y-4">
        <div>
          <h2 className="text-body font-bold">Cómo quieres que te avisemos</h2>
          <p className="mt-1 text-body-sm text-ash">
            Hoy las alertas llegan dentro de la aplicación. El correo y Telegram quedan guardados
            para cuando se activen.
          </p>
        </div>

        {isPending ? (
          <Skeleton className="h-40 w-full" />
        ) : isError ? (
          <Alert variant="danger">No pudimos cargar tus preferencias.</Alert>
        ) : (
          <div className="space-y-4">
            {CANALES.map(({ canal, titulo, ayuda }) => (
              <div key={canal} className="space-y-3 border border-concrete p-4">
                <Checkbox
                  label={<span className="font-bold">{titulo}</span>}
                  hint={ayuda}
                  checked={activos[canal]}
                  onChange={(e) => setActivos((a) => ({ ...a, [canal]: e.target.checked }))}
                />
                {canal === 'TELEGRAM' && activos.TELEGRAM && (
                  <Field label="ID de chat de Telegram" htmlFor="tg-chat" error={errorChat}>
                    <Input
                      id="tg-chat"
                      value={chatId}
                      onChange={(e) => setChatId(e.target.value)}
                      inputMode="numeric"
                    />
                  </Field>
                )}
              </div>
            ))}

            {guardar.isError && <Alert variant="danger">{mensajeError(guardar.error)}</Alert>}
            {guardado && <Alert variant="success">Preferencias guardadas.</Alert>}
            <Button onClick={onGuardar} loading={guardar.isPending}>
              Guardar preferencias
            </Button>
          </div>
        )}
      </section>
    </div>
  )
}
