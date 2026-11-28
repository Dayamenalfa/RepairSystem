import { useEffect, useState } from 'react'
import { Alert, Button, Field, Modal, Textarea } from '@/components/ui'
import { useResponderOrden } from '@/hooks/useOrdenes'
import { mensajeError } from '@/lib/errores'

interface Props {
  ordenId: number
  accion: 'APROBAR' | 'RECHAZAR' | null
  onClose: () => void
}

export function RespuestaOrdenModal({ ordenId, accion, onClose }: Props) {
  const [motivo, setMotivo] = useState('')
  const responder = useResponderOrden(ordenId)

  useEffect(() => {
    if (accion) {
      setMotivo('')
      responder.reset()
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [accion])

  if (!accion) return null
  const aprobar = accion === 'APROBAR'

  return (
    <Modal
      open
      onClose={onClose}
      size="sm"
      title={aprobar ? 'Aprobar el costo' : 'Rechazar el costo'}
    >
      <div className="space-y-4">
        {responder.isError && <Alert variant="danger">{mensajeError(responder.error)}</Alert>}
        {aprobar ? (
          <p className="text-body-sm text-carbon">
            Al aprobar, el taller empezará la reparación con el costo indicado.
          </p>
        ) : (
          <>
            <Alert variant="warning">
              Si rechazas, la orden se cancela y el equipo queda listo para retirar.
            </Alert>
            <Field label="Motivo (opcional)" htmlFor="resp-motivo">
              <Textarea
                id="resp-motivo"
                value={motivo}
                onChange={(e) => setMotivo(e.target.value)}
                className="min-h-20"
              />
            </Field>
          </>
        )}
        <div className="flex justify-end gap-2 pt-2">
          <Button variant="secondary" onClick={onClose} disabled={responder.isPending}>
            Volver
          </Button>
          <Button
            variant={aprobar ? 'primary' : 'danger'}
            loading={responder.isPending}
            onClick={() =>
              responder.mutate(
                { accion, motivo: motivo.trim() || undefined },
                { onSuccess: onClose },
              )
            }
          >
            {aprobar ? 'Aprobar' : 'Rechazar'}
          </Button>
        </div>
      </div>
    </Modal>
  )
}
